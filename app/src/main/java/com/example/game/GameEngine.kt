package com.example.game

import android.graphics.PointF
import androidx.compose.ui.graphics.Color
import java.util.Random
import kotlin.math.*

// 1. Data Models for game entities
data class GamePlayer(
    val id: Int, // 0 is local human player, 1..99 are tactical bots
    val name: String,
    var x: Float,
    var y: Float,
    var angle: Float = 0f,
    var hp: Int = 100,
    var maxHp: Int = 100,
    var shield: Int = 0, // Armor: Up to 100
    var armorLevel: Int = 0, // Vest: 0, 1, 2, 3
    var helmetLevel: Int = 0, // Helmet: 0, 1, 2, 3
    var currentGun: GameWeapon = WeaponLibrary.M416,
    var ammoInClip: Int = 30,
    var totalAmmo: Int = 90,
    var isDead: Boolean = false,
    var isParachuting: Boolean = true,
    var parachuteTimeLeft: Float = 5.0f, // parachute phase duration in seconds
    var kills: Int = 0,
    var damageDealt: Int = 0,
    var rating: Int = 1200,
    var rankOffset: Int = 100, // Simulated rank in this match (100 down to 1)
    var stateTimer: Float = 0f, // AI state timers
    var behaviorState: AIState = AIState.WANDERING,
    var lastShotTime: Long = 0,
    val isBot: Boolean = id != 0
)

enum class AIState {
    WANDERING, LOOTING, CHASING, CAMPING, ESCAPING_ZONE
}

data class GameWeapon(
    val name: String,
    val damage: Int,
    val range: Float,
    val spread: Float,
    val fireRateMs: Long,
    val clipSize: Int,
    val bulletSpeed: Float,
    val color: Color,
    val ammoType: String
)

object WeaponLibrary {
    val M416 = GameWeapon("M416", damage = 28, range = 400f, spread = 0.08f, fireRateMs = 130, clipSize = 30, bulletSpeed = 16f, Color(0xFF33CCFF), "5.56mm")
    val AKM = GameWeapon("AKM", damage = 42, range = 350f, spread = 0.18f, fireRateMs = 170, clipSize = 30, bulletSpeed = 14f, Color(0xFFFF9933), "7.62mm")
    val AWM = GameWeapon("AWM", damage = 110, range = 800f, spread = 0.01f, fireRateMs = 1800, clipSize = 5, bulletSpeed = 24f, Color(0xFF33FF33), ".300 Magnum")
    val Groza = GameWeapon("Groza", damage = 38, range = 280f, spread = 0.15f, fireRateMs = 95, clipSize = 30, bulletSpeed = 15f, Color(0xFFFF3333), "7.62mm")
}

data class GroundLoot(
    val id: String,
    val x: Float,
    val y: Float,
    val name: String,
    val type: LootType,
    val quantity: Int = 1,
    var color: Color = Color.Yellow
)

enum class LootType {
    WEAPON, AMMO, ARMOR, HELMET, FIRST_AID, MED_KIT, DRINK
}

data class Projectile(
    var id: String,
    var x: Float,
    var y: Float,
    var dx: Float,
    var dy: Float,
    val bulletSpeed: Float,
    val damage: Int,
    val ownerId: Int,
    val maxRange: Float,
    var distanceTraveled: Float = 0f,
    val color: Color = Color.Yellow
)

data class Decal(
    val x: Float,
    val y: Float,
    val color: Color,
    val size: Float,
    var alpha: Float = 1.0f,
    val maxAge: Float = 3.0f, // seconds
    var age: Float = 0f
)

data class KillFeedEntry(
    val killer: String,
    val victim: String,
    val weapon: String,
    val isVictimPlayer: Boolean = false,
    val isKillerPlayer: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

data class PlayZone(
    var centerX: Float = 1000f,
    var centerY: Float = 1000f,
    var currentRadius: Float = 1000f,
    var nextCenterX: Float = 1000f,
    var nextCenterY: Float = 1000f,
    var nextRadius: Float = 700f,
    var state: ZoneState = ZoneState.WAITING,
    var timeLeft: Int = 45, // seconds count
    var shrinkProgress: Float = 0f // 0f to 1f
)

enum class ZoneState {
    WAITING, SHRINKING
}

// Simple static structures on map
data class MapStructure(
    val x: Float,
    val y: Float,
    val radius: Float,
    val isHidingObstacle: Boolean, // Player cannot walk through, blocks shots
    val type: StructureType
)

enum class StructureType {
    BUNKER, ROCK, TREE, CRATE
}

// 2. Main Game Simulation System
class GameEngine {
    val mapSize = 2000f
    private val random = Random()

    // Key collections
    val players = mutableMapOf<Int, GamePlayer>()
    val projectiles = mutableListOf<Projectile>()
    val lootItems = mutableListOf<GroundLoot>()
    val decals = mutableListOf<Decal>()
    val killFeed = mutableListOf<KillFeedEntry>()
    val structures = mutableListOf<MapStructure>()

    // Current play zone
    var zone = PlayZone()
    var zoneStage = 1

    // Healing phase
    var healTimer: Float = 0f // > 0 holds healing duration
    var healType: LootType? = null

    // Player inputs
    var playerInputDx = 0f
    var playerInputDy = 0f
    var playerAimAngle = 0f

    // Flight plane variables (Parachute landing phase)
    var planeX = -100f
    var planeY = 1000f
    var planeSpeed = 150f // units per second
    var hasEjected = false
    var totalElapsedTime = 0f

    init {
        resetGame()
    }

    fun resetGame() {
        players.clear()
        projectiles.clear()
        lootItems.clear()
        decals.clear()
        killFeed.clear()
        structures.clear()

        zoneStage = 1
        zone = PlayZone(
            centerX = 1000f,
            centerY = 1000f,
            currentRadius = 1000f,
            nextCenterX = 1000f + (random.nextFloat() * 200 - 100),
            nextCenterY = 1000f + (random.nextFloat() * 200 - 100),
            nextRadius = 650f,
            state = ZoneState.WAITING,
            timeLeft = 40
        )

        hasEjected = false
        planeX = -100f
        planeY = 300f + random.nextFloat() * 1400f // random horizontal path
        totalElapsedTime = 0f
        healTimer = 0f
        healType = null

        // Generate structures (Bunkers, rocks, trees)
        generateStructures()

        // Generate player
        val defaultName = "SardarPlayer"
        players[0] = GamePlayer(
            id = 0,
            name = defaultName,
            x = 1000f,
            y = 1000f,
            hp = 100,
            currentGun = WeaponLibrary.M416,
            isParachuting = true,
            parachuteTimeLeft = 5.0f,
            kills = 0
        )

        // Generate 99 opponent bots
        for (i in 1..99) {
            // Distribute randomly across the safe landing zones
            val bx = 100f + random.nextFloat() * 1800f
            val by = 100f + random.nextFloat() * 1800f
            val bWeapon = when (random.nextInt(4)) {
                0 -> WeaponLibrary.M416
                1 -> WeaponLibrary.AKM
                2 -> WeaponLibrary.AWM
                else -> WeaponLibrary.Groza
            }
            players[i] = GamePlayer(
                id = i,
                name = getRandomBotName(i),
                x = bx,
                y = by,
                hp = 100,
                currentGun = bWeapon,
                ammoInClip = bWeapon.clipSize,
                isParachuting = true,
                parachuteTimeLeft = 2.0f + random.nextFloat() * 4.0f,
                kills = 0,
                behaviorState = AIState.WANDERING
            )
        }

        // Spawn starting loot on the ground
        spawnLoot()
    }

    private fun generateStructures() {
        // Center bunker
        structures.add(MapStructure(1000f, 1000f, 60f, true, StructureType.BUNKER))
        structures.add(MapStructure(500f, 500f, 40f, true, StructureType.BUNKER))
        structures.add(MapStructure(1500f, 1500f, 40f, true, StructureType.BUNKER))
        structures.add(MapStructure(1500f, 500f, 40f, true, StructureType.BUNKER))
        structures.add(MapStructure(500f, 1500f, 40f, true, StructureType.BUNKER))

        // Scatter Rocks and Trees
        for (i in 1..60) {
            val rx = 100f + random.nextFloat() * 1800f
            val ry = 100f + random.nextFloat() * 1800f
            // Ensure not too close to center bunker
            if (hypot(rx - 1000f, ry - 1000f) < 100f) continue
            val size = 15f + random.nextFloat() * 15f
            val isTree = random.nextBoolean()
            structures.add(MapStructure(rx, ry, size, !isTree, if (isTree) StructureType.TREE else StructureType.ROCK))
        }
    }

    private fun spawnLoot() {
        // Spawn loot dynamically in bunkers and random fields
        structures.forEach { struct ->
            // 2 items near each structure
            repeat(2) {
                val distance = struct.radius + 20f + random.nextFloat() * 30f
                val angle = random.nextFloat() * 2 * PI.toFloat()
                val lx = struct.x + cos(angle) * distance
                val ly = struct.y + sin(angle) * distance
                spawnRandomItemAt(lx, ly)
            }
        }

        // Spawn airdrops & supply piles
        repeat(30) {
            val lx = 100f + random.nextFloat() * 1800f
            val ly = 100f + random.nextFloat() * 1800f
            spawnRandomItemAt(lx, ly)
        }
    }

    private fun spawnRandomItemAt(x: Float, y: Float) {
        val rand = random.nextInt(100)
        val (name, type, qty, color) = when {
            rand < 15 -> Quad(WeaponLibrary.AKM.name, LootType.WEAPON, 1, Color(0xFFFF9933))
            rand < 25 -> Quad(WeaponLibrary.Groza.name, LootType.WEAPON, 1, Color(0xFFFF3333))
            rand < 30 -> Quad(WeaponLibrary.AWM.name, LootType.WEAPON, 1, Color(0xFF33FF33))
            rand < 45 -> Quad("Level 3 Vest", LootType.ARMOR, 3, Color(0xFFCCCC33))
            rand < 60 -> Quad("Level 2 Helmet", LootType.HELMET, 2, Color(0xFFCCCC33))
            rand < 75 -> Quad("First Aid Kit", LootType.FIRST_AID, 1, Color(0xFF33FF63))
            rand < 85 -> Quad("Med Kit", LootType.MED_KIT, 1, Color(0xFF33FFB0))
            else -> Quad("Energy Drink", LootType.DRINK, 2, Color(0xFF339FFF))
        }
        lootItems.add(GroundLoot(
            id = "loot_${random.nextInt(1000000)}",
            x = x,
            y = y,
            name = name,
            type = type,
            quantity = qty,
            color = color
        ))
    }

    fun initiateEject() {
        if (!hasEjected && players[0]?.isParachuting == true) {
            hasEjected = true
            players[0]?.x = planeX
            players[0]?.y = planeY
            players[0]?.parachuteTimeLeft = 3.0f // Let player slide down rapidly
            addSystemFeed("SardarPlayer jumped from flight! Free falling...")
        }
    }

    // Step the simulation by dt (delta time in physical seconds)
    fun update(dt: Float) {
        totalElapsedTime += dt

        // 1. Flight Phase
        if (players[0]?.isParachuting == true && !hasEjected) {
            planeX += planeSpeed * dt
            if (planeX > mapSize + 200f) {
                // Auto-eject if reached end of map
                initiateEject()
            }
            return
        }

        // 2. Parachute landing slide
        players.values.forEach { p ->
            if (p.isParachuting) {
                p.parachuteTimeLeft -= dt
                if (p.parachuteTimeLeft <= 0) {
                    p.isParachuting = false
                    if (p.id == 0) addSystemFeed("Landed! Grab weapon and take cover.")
                } else if (p.id == 0) {
                    // Drift player towards center as they steer slightly
                    p.x += playerInputDx * 150f * dt
                    p.y += playerInputDy * 150f * dt
                    p.x = p.x.coerceIn(50f, mapSize - 50f)
                    p.y = p.y.coerceIn(50f, mapSize - 50f)
                } else {
                    // Bots landing slide drift
                    p.x += (random.nextFloat() * 60f - 30f) * dt
                    p.y += (random.nextFloat() * 60f - 30f) * dt
                }
            }
        }

        // 3. Update Human Player Movement & Healing
        val player = players[0]
        if (player != null && !player.isDead && !player.isParachuting) {
            // Apply Movement speed based on armor weight
            val speedModifier = 1.0f - (player.armorLevel * 0.05f)
            val moveSpeed = 160f * speedModifier

            val nx = player.x + playerInputDx * moveSpeed * dt
            val ny = player.y + playerInputDy * moveSpeed * dt

            // Limit boundary
            val finalPoint = resolveCollisions(player.x, player.y, nx, ny, 16f)
            player.x = finalPoint.x.coerceIn(10f, mapSize - 10f)
            player.y = finalPoint.y.coerceIn(10f, mapSize - 10f)

            // Retouch player facing angle
            if (playerInputDx != 0f || playerInputDy != 0f) {
                player.angle = atan2(playerInputDy, playerInputDx)
            } else {
                player.angle = playerAimAngle
            }

            // Healing countdown
            if (healTimer > 0f) {
                healTimer -= dt
                if (healTimer <= 0f) {
                    applyHealing()
                }
            }
        }

        // 4. Update Projectiles
        val projIterator = projectiles.iterator()
        while (projIterator.hasNext()) {
            val proj = projIterator.next()
            val movementDist = proj.bulletSpeed * 60f * dt // speed scaling
            proj.x += proj.dx * movementDist
            proj.y += proj.dy * movementDist
            proj.distanceTraveled += movementDist

            // Check structure obstacles collision
            var hitObstacle = false
            for (struct in structures) {
                if (struct.isHidingObstacle && hypot(proj.x - struct.x, proj.y - struct.y) < struct.radius) {
                    hitObstacle = true
                    break
                }
            }

            // Check boundary
            if (proj.x < 0 || proj.x > mapSize || proj.y < 0 || proj.y > mapSize || proj.distanceTraveled > proj.maxRange || hitObstacle) {
                // Spawn impact dust
                decals.add(Decal(proj.x, proj.y, Color.LightGray, size = 6f, alpha = 0.8f))
                projIterator.remove()
                continue
            }

            // Check player collisions
            var targetHit = false
            for (target in players.values) {
                if (target.isDead || target.isParachuting || target.id == proj.ownerId) continue

                val dist = hypot(proj.x - target.x, proj.y - target.y)
                if (dist < 18f) { // combat circle radius
                    applyDamage(proj.ownerId, target, proj.damage)
                    targetHit = true
                    break
                }
            }

            if (targetHit) {
                projIterator.remove()
            }
        }

        // 5. Update Decals & Splatters (Fade out)
        val decalIterator = decals.iterator()
        while (decalIterator.hasNext()) {
            val d = decalIterator.next()
            d.age += dt
            d.alpha = (1.0f - d.age / d.maxAge).coerceIn(0f, 1f)
            if (d.age >= d.maxAge) {
                decalIterator.remove()
            }
        }

        // 6. Update Bots AI (Autonomous movement, target acquisition, looting, blue zone survival)
        updateBotsAI(dt)

        // 7. Update Play Zone & Damage Outside
        updateZoneCircle(dt)

        // 8. Clean up Dead players
        // Simulate background global battles for far away bots to dynamically shrink alive players count
        simulateBackgroundFights(dt)
        
        // Remove dead players, turn them to Loot Chests!
        players.values.forEach { p ->
            if (p.isDead && !decals.any { d -> d.x == p.x && d.y == p.y && d.color == Color.Yellow }) {
                // Drop dead player golden loot crate on floor containing random accessories and weaponry!
                spawnLootBoxAt(p.x, p.y, p.name)
            }
        }
    }

    private fun applyHealing() {
        val p = players[0] ?: return
        when (healType) {
            LootType.FIRST_AID -> {
                p.hp = max(p.hp, 75)
                addSystemFeed("Used First Aid Kit. HP restored to 75.")
            }
            LootType.MED_KIT -> {
                p.hp = 100
                addSystemFeed("Used Emergency Med Kit. Health fully restored!")
            }
            LootType.DRINK -> {
                p.hp = min(100, p.hp + 30) // boost heal instantly
                addSystemFeed("Drank Energy Drink. HP boosted!")
            }
            else -> {}
        }
        healType = null
        healTimer = 0f
    }

    fun startHealing(type: LootType) {
        if (players[0]?.isDead == true || players[0]?.isParachuting == true) return
        val currentHp = players[0]?.hp ?: 100
        if (currentHp >= 100 && type != LootType.DRINK) {
            addSystemFeed("Health is already full!")
            return
        }
        if (currentHp >= 75 && type == LootType.FIRST_AID) {
            addSystemFeed("Cannot use First Aid Kit above 75 HP.")
            return
        }

        healType = type
        healTimer = when (type) {
            LootType.FIRST_AID -> 6.0f
            LootType.MED_KIT -> 8.0f
            LootType.DRINK -> 4.0f
            else -> 0f
        }
        addSystemFeed("Using ${type.name.replace("_", " ").lowercase().replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }}... Stay still!")
    }

    // Dynamic collision resolution against impassable objects
    private fun resolveCollisions(ox: Float, oy: Float, nx: Float, ny: Float, radius: Float): PointF {
        var finalX = nx
        var finalY = ny

        for (struct in structures) {
            if (!struct.isHidingObstacle) continue // Trees and rocks only block path depending on physics rules (lets make rocks & bunkers impassable)
            if (struct.type == StructureType.TREE) continue // trees are penetrable, rocks/bunkers block!

            val dist = hypot(finalX - struct.x, finalY - struct.y)
            val minDist = struct.radius + radius
            if (dist < minDist) {
                // push out
                val angle = atan2(finalY - struct.y, finalX - struct.x)
                finalX = struct.x + cos(angle) * minDist
                finalY = struct.y + sin(angle) * minDist
            }
        }
        return PointF(finalX, finalY)
    }

    private fun applyDamage(attackerId: Int, victim: GamePlayer, baseDamage: Int) {
        if (victim.isDead || victim.isParachuting) return

        // Calculate mitigation from armor
        var damage = baseDamage.toFloat()
        if (victim.shield > 0) {
            val mitigationPercent = when(victim.armorLevel) {
                1 -> 0.30f
                2 -> 0.40f
                3 -> 0.55f
                else -> 0f
            }
            val armorAbsorbed = damage * mitigationPercent
            victim.shield = max(0, (victim.shield - armorAbsorbed).toInt())
            damage -= armorAbsorbed
        }

        // Apply health reduction
        victim.hp = max(0, victim.hp - damage.toInt())

        // Save damage statistic
        if (attackerId == 0) {
            players[0]?.damageDealt = (players[0]?.damageDealt ?: 0) + damage.toInt()
        }

        // Add blood splatter particle decal
        repeat(3) {
            decals.add(Decal(
                x = victim.x + (random.nextFloat() * 14f - 7f),
                y = victim.y + (random.nextFloat() * 14f - 7f),
                color = Color(0xFFE50914), // Dark blood red
                size = 4f + random.nextFloat() * 8f,
                alpha = 0.9f,
                maxAge = 1.5f + random.nextFloat() * 1.5f
            ))
        }

        // Check if victim died
        if (victim.hp <= 0) {
            victim.isDead = true
            val killer = players[attackerId]
            killer?.let { it.kills += 1 }

            val killerName = killer?.name ?: "BlueZone"
            val victimName = victim.name

            val entry = KillFeedEntry(
                killer = killerName,
                victim = victimName,
                weapon = killer?.currentGun?.name ?: "BlueZone",
                isVictimPlayer = victim.id == 0,
                isKillerPlayer = attackerId == 0
            )
            killFeed.add(0, entry)
            if (killFeed.size > 8) killFeed.removeAt(8) // Keep feed short

            if (victim.id == 0) {
                addSystemFeed("☠️ You were killed by $killerName with ${killer?.currentGun?.name ?: "M416"}!")
            } else if (attackerId == 0) {
                addSystemFeed("🔥 You killed $victimName with ${killer?.currentGun?.name ?: "M416"}!")
            }
        }
    }

    private fun spawnLootBoxAt(x: Float, y: Float, name: String) {
        // Adds special glowing death chest containing high-grade accessories and ammunition
        val boxGold = GroundLoot(
            id = "death_crate_${random.nextInt(1000000)}",
            x = x,
            y = y,
            name = "Crate of $name",
            type = LootType.MED_KIT,
            quantity = 1,
            color = Color(0xFFFFCC00) // Golden glowing chest
        )
        lootItems.add(boxGold)

        // Drop extra ammo stack next to it
        lootItems.add(GroundLoot(
            id = "ammo_${random.nextInt(1000000)}",
            x = x + 12f,
            y = y - 10f,
            name = "Airdrop Ammo (7.62mm & 5.56mm)",
            type = LootType.AMMO,
            quantity = 60,
            color = Color(0xFF00FFCC)
        ))
    }

    private fun updateBotsAI(dt: Float) {
        val curTime = System.currentTimeMillis()

        players.values.forEach { b ->
            if (!b.isBot || b.isDead || b.isParachuting) return@forEach

            b.stateTimer -= dt
            
            // Check play zone urgency - escape the danger!
            val distToZoneCenter = hypot(b.x - zone.centerX, b.y - zone.centerY)
            if (distToZoneCenter > zone.currentRadius - 50f) {
                b.behaviorState = AIState.ESCAPING_ZONE
            } else if (b.stateTimer <= 0) {
                // Shift general behavior state
                b.behaviorState = when (random.nextInt(5)) {
                    0, 1 -> AIState.WANDERING
                    2 -> AIState.LOOTING
                    3 -> AIState.CAMPING
                    else -> AIState.WANDERING
                }
                b.stateTimer = 5f + random.nextFloat() * 8f
            }

            // Execute current behavior
            when (b.behaviorState) {
                AIState.ESCAPING_ZONE -> {
                    // Navigate directly back into white safe circle inner zone
                    val dx = zone.centerX - b.x
                    val dy = zone.centerY - b.y
                    val dist = hypot(dx, dy)
                    if (dist > 0.1f) {
                        b.angle = atan2(dy, dx)
                        val step = 150f * dt // faster in desperation
                        b.x += (dx / dist) * step
                        b.y += (dy / dist) * step
                    }
                }
                AIState.WANDERING -> {
                    // Slight continuous walking
                    b.angle += (random.nextFloat() * 1.5f - 0.75f) * dt
                    val step = 80f * dt
                    val nx = b.x + cos(b.angle) * step
                    val ny = b.y + sin(b.angle) * step
                    val finalP = resolveCollisions(b.x, b.y, nx, ny, 16f)
                    b.x = finalP.x.coerceIn(20f, mapSize - 20f)
                    b.y = finalP.y.coerceIn(20f, mapSize - 20f)
                }
                AIState.LOOTING -> {
                    // Walk towards closest items on floor to simulate looting
                    if (lootItems.isNotEmpty()) {
                        val closestLoot = lootItems.minByOrNull { hypot(it.x - b.x, it.y - b.y) }
                        closestLoot?.let { cl ->
                            val dx = cl.x - b.x
                            val dy = cl.y - b.y
                            val dist = hypot(dx, dy)
                            if (dist < 20f) {
                                // Simulate loots
                                lootItems.remove(cl)
                                b.behaviorState = AIState.WANDERING // revert state
                            } else {
                                b.angle = atan2(dy, dx)
                                b.x += (dx / dist) * 110f * dt
                                b.y += (dy / dist) * 110f * dt
                            }
                        }
                    } else {
                        b.behaviorState = AIState.WANDERING
                    }
                }
                AIState.CAMPING -> {
                    // Remain completely static, but rotate cautiously looking for targets
                    b.angle += 0.8f * dt
                }
                else -> {}
            }

            // Tactical Shooting check - acquire nearby targets visible to bot
            var target: GamePlayer? = null
            var minDist = 400f // Combat vision length for bots

            players.values.forEach { possibleTarget ->
                if (possibleTarget.id == b.id || possibleTarget.isDead || possibleTarget.isParachuting) return@forEach
                val dist = hypot(possibleTarget.x - b.x, possibleTarget.y - b.y)
                if (dist < minDist) {
                    minDist = dist
                    target = possibleTarget
                }
            }

            // Shoot at acquired target
            if (target != null) {
                val t = target!!
                val dx = t.x - b.x
                val dy = t.y - b.y
                b.angle = atan2(dy, dx) // Rotate facing the victim

                // Respect fire rate limit of current automated weapon
                if (curTime - b.lastShotTime > b.currentGun.fireRateMs) {
                    b.lastShotTime = curTime
                    fireProjectile(b.id, b.x, b.y, b.angle, b.currentGun)
                }
            }
        }
    }

    private fun fireProjectile(ownerId: Int, sx: Float, sy: Float, angle: Float, gun: GameWeapon) {
        // Apply random bullet spread calculation
        val spreadAngle = angle + (random.nextFloat() * gun.spread - gun.spread / 2f)
        val bulletDx = cos(spreadAngle)
        val bulletDy = sin(spreadAngle)

        projectiles.add(Projectile(
            id = "bullet_${random.nextInt(1000000)}",
            x = sx,
            y = sy,
            dx = bulletDx,
            dy = bulletDy,
            bulletSpeed = gun.bulletSpeed,
            damage = gun.damage,
            ownerId = ownerId,
            maxRange = gun.range,
            color = gun.color
        ))
    }

    fun firePlayerActiveWeapon() {
        val player = players[0] ?: return
        if (player.isDead || player.isParachuting || healType != null) return

        if (player.ammoInClip <= 0) {
            // Initiate automatic gun reloading sequence
            reloadPlayerWeapon()
            return
        }

        val curTime = System.currentTimeMillis()
        if (curTime - player.lastShotTime > player.currentGun.fireRateMs) {
            player.lastShotTime = curTime
            player.ammoInClip -= 1
            
            // Fire projectile tracer
            fireProjectile(0, player.x, player.y, player.angle, player.currentGun)
        }
    }

    fun reloadPlayerWeapon() {
        val player = players[0] ?: return
        if (player.isDead || player.isParachuting) return
        val gun = player.currentGun
        if (player.ammoInClip == gun.clipSize) return

        val needed = gun.clipSize - player.ammoInClip
        val loaded = min(needed, player.totalAmmo)
        if (loaded > 0) {
            player.ammoInClip += loaded
            player.totalAmmo -= loaded
            addSystemFeed("Reloaded! Gun loaded with $loaded bullets.")
        } else {
            addSystemFeed("No Ammo remaining! Loot weapon crates on the ground.")
        }
    }

    private fun updateZoneCircle(dt: Float) {
        val secPassed = (random.nextInt(100) < 2) // trigger decrement timer naturally
        if (secPassed && zone.timeLeft > 0) {
            zone.timeLeft -= 1
            if (zone.timeLeft == 0) {
                zone.state = ZoneState.SHRINKING
                zone.shrinkProgress = 0f
                addSystemFeed("⚠️ Hazard Warning: The Playzone is shrinking! Move inside the white circle.")
            }
        }

        if (zone.state == ZoneState.SHRINKING) {
            zone.shrinkProgress += 0.05f * dt // shrinks over ~20 seconds
            if (zone.shrinkProgress >= 1f) {
                // Completed shrinking, reset stage
                zone.currentRadius = zone.nextRadius
                zone.centerX = zone.nextCenterX
                zone.centerY = zone.nextCenterY

                zoneStage += 1
                val newRadius = when (zoneStage) {
                    2 -> 350f
                    3 -> 150f
                    else -> 0f
                }
                zone.nextRadius = newRadius
                // Compute random nesting center inside previous sphere to ensure maps stay compressed
                val maxOffset = (zone.currentRadius - zone.nextRadius).coerceAtLeast(0f)
                val randAngle = random.nextFloat() * 2 * PI.toFloat()
                val offsetDist = random.nextFloat() * maxOffset * 0.7f
                zone.nextCenterX = zone.centerX + cos(randAngle) * offsetDist
                zone.nextCenterY = zone.centerY + sin(randAngle) * offsetDist

                zone.timeLeft = 50 - zoneStage * 10
                zone.state = ZoneState.WAITING
                addSystemFeed("Playzone stabilized. Next safe circle mapped!")
            } else {
                // Interpolate current circles dynamically towards destination
                val ratio = zone.shrinkProgress
                zone.currentRadius = zone.currentRadius + (zone.nextRadius - zone.currentRadius) * ratio
                zone.centerX = zone.centerX + (zone.nextCenterX - zone.centerX) * ratio
                zone.centerY = zone.centerY + (zone.nextCenterY - zone.centerY) * ratio
            }
        }

        // Apply external toxic playzone radiation damage to players outside the current active circle boundary
        players.values.forEach { p ->
            if (p.isDead || p.isParachuting) return@forEach

            val dist = hypot(p.x - zone.centerX, p.y - zone.centerY)
            if (dist > zone.currentRadius) {
                // Damage ramps up as zones get tighter
                val zoneDps = when (zoneStage) {
                    1 -> 1
                    2 -> 3
                    3 -> 8
                    else -> 15
                }
                applyDamage(-1, p, zoneDps) // ownerId = -1 is the radioactive bluezone
            }
        }
    }

    private fun simulateBackgroundFights(dt: Float) {
        // Randomly eliminate autonomous distant bots to mimic server progression
        val currentAlive = getAlivePlayersCount()
        if (currentAlive > 1 && random.nextInt(1000) < 6) {
            // Select active bots to battle each other randomly in backstages
            val livingBots = players.values.filter { it.isBot && !it.isDead && !it.isParachuting }
            if (livingBots.size >= 2) {
                val b1 = livingBots[random.nextInt(livingBots.size)]
                val b2 = livingBots.filter { it.id != b1.id }[random.nextInt(livingBots.size - 1)]

                // b1 kills b2
                b2.isDead = true
                b1.kills += 1

                val guns = listOf("M416", "AKM", "Groza", "AWM", "Frag Grenade")
                val selectedGun = guns[random.nextInt(guns.size)]

                val entry = KillFeedEntry(
                    killer = b1.name,
                    victim = b2.name,
                    weapon = selectedGun,
                    isVictimPlayer = false,
                    isKillerPlayer = false
                )
                killFeed.add(0, entry)
                if (killFeed.size > 8) killFeed.removeAt(8)
            }
        }
    }

    // Interactive Loot Item Picking function
    fun tryPickLoot() {
        val player = players[0] ?: return
        if (player.isDead || player.isParachuting) return

        var itemPicked = false
        val itemIterator = lootItems.iterator()
        while (itemIterator.hasNext()) {
            val item = itemIterator.next()
            val dist = hypot(item.x - player.x, item.y - player.y)
            if (dist < 40f) { // pickable standing range
                // Apply looted items
                when (item.type) {
                    LootType.WEAPON -> {
                        val chosenWeapon = when (item.name) {
                            "AKM" -> WeaponLibrary.AKM
                            "Groza" -> WeaponLibrary.Groza
                            "AWM" -> WeaponLibrary.AWM
                            else -> WeaponLibrary.M416
                        }
                        player.currentGun = chosenWeapon
                        player.ammoInClip = chosenWeapon.clipSize
                        player.totalAmmo += chosenWeapon.clipSize * 2
                        addSystemFeed("🎒 Picked up Weapon: ${chosenWeapon.name} (${chosenWeapon.ammoType})")
                    }
                    LootType.AMMO -> {
                        player.totalAmmo += 90
                        addSystemFeed("🎒 Looted Extra Ammo +90 Round stack!")
                    }
                    LootType.ARMOR -> {
                        player.armorLevel = item.quantity
                        player.shield = 100
                        addSystemFeed("🛡️ Equipped Level ${item.quantity} Armor Vest (Shield fully restored)!")
                    }
                    LootType.HELMET -> {
                        player.helmetLevel = item.quantity
                        player.shield = min(100, player.shield + 50)
                        addSystemFeed("🪖 Secured Level ${item.quantity} Helmet Armor!")
                    }
                    LootType.FIRST_AID, LootType.MED_KIT, LootType.DRINK -> {
                        // Store inside virtual medical stash (simulated on dynamic click panel)
                        incrementMedicCounter(item.type)
                        addSystemFeed("🎒 Picked up medical supply item: ${item.name}")
                    }
                }
                itemPicked = true
                itemIterator.remove()
                break // Pick one item per button tap to avoid instant floor clearing
            }
        }
        if (!itemPicked) {
            addSystemFeed("No loot crate within proximity range!")
        }
    }

    // Track medical inventory counters for screen buttons
    var firstAidCount = 2
    var medKitCount = 1
    var drinkCount = 3

    private fun incrementMedicCounter(type: LootType) {
        when (type) {
            LootType.FIRST_AID -> firstAidCount += 1
            LootType.MED_KIT -> medKitCount += 1
            LootType.DRINK -> drinkCount += 1
            else -> {}
        }
    }

    fun useMedicCounter(type: LootType): Boolean {
        when (type) {
            LootType.FIRST_AID -> {
                if (firstAidCount > 0) {
                    firstAidCount -= 1
                    startHealing(LootType.FIRST_AID)
                    return true
                }
            }
            LootType.MED_KIT -> {
                if (medKitCount > 0) {
                    medKitCount -= 1
                    startHealing(LootType.MED_KIT)
                    return true
                }
            }
            LootType.DRINK -> {
                if (drinkCount > 0) {
                    drinkCount -= 1
                    startHealing(LootType.DRINK)
                    return true
                }
            }
            else -> {}
        }
        addSystemFeed("Stash empty! Hunt for medical packs.")
        return false
    }

    fun getAlivePlayersCount(): Int {
        return players.values.count { !it.isDead }
    }

    private fun addSystemFeed(msg: String) {
        killFeed.add(0, KillFeedEntry(
            killer = "SYSTEM",
            victim = msg,
            weapon = "",
            isVictimPlayer = true
        ))
        if (killFeed.size > 8) killFeed.removeAt(8)
    }

    private fun getRandomBotName(id: Int): String {
        val names = listOf(
            "Raptor_Tactical", "ShadowNinja", "GhostGunner", "ZeroCool", "Matrix_Reborn",
            "Sniper_Boss", "DreadKnight", "AlphaSpec", "ViperSlayer", "PhoenixFire",
            "ToxicHazard", "IronWill", "ApexPredator", "DeathStroke", "NightHunter",
            "SavageGamer", "StormBringer", "Reaper99", "BulletStorm", "WarMachine",
            "DarkLord", "OverWatch", "DeadEye", "Agent_47", "SlayerPro",
            "RogueAgent", "SteelShield", "CyberSoldier", "SpectreTask", "Maverick",
            "Buster_Max", "PhantomGamer", "SpitFire", "WildCard", "ThunderStrike",
            "NeonWraith", "AsphaltRider", "TriggerHappy", "SilentBullet", "FalconEye",
            "GladiatorX", "VanguardElite", "SentryBot", "HydraForce", "Crusher_V",
            "TacticalPanda", "OmegaSquad", "RazorSharp", "TitanGrip", "WreckingBall"
        )
        return names[(id + 13) % names.size] + "#${10 + id * 3}"
    }
}

// Convenient holder for image loads Helper
data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
