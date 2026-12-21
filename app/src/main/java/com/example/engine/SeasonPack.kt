package com.example.engine

import com.example.model.*
import java.io.InputStream
import java.util.zip.GZIPInputStream
import kotlin.math.log10
import kotlin.math.roundToInt

/** Only the compact roster is resident. Build detailed player cards as they become visible. */
internal class SeasonPack private constructor(
    val leagues: List<LeagueDefinition>,
    val clubs: List<Club>,
    val logos: Map<String, String>,
    val portraits: Map<String, String>,
    private val bios: List<Bio>,
    private val featured: Map<String, RealPlayerPreset>
) {
    val byLeague = clubs.groupBy { it.leagueId }
    val byId = clubs.associateBy { it.id }
    val byTier = clubs.groupBy { it.tier }
    val byName = clubs.groupBy { it.name }.mapNotNull { (name, list) ->
        list.singleOrNull()?.let { name to it.id }
    }.toMap()

    private data class Bio(
        val clubId: String, val member: SquadMemberInfo, val country: String, val contract: Int,
        val value: Long, val birthday: String, val city: String, val height: Int, val foot: String
    )

    private fun preset(bio: Bio): RealPlayerPreset {
        val m = bio.member
        val club = byId.getValue(bio.clubId)
        val v = m.overall
        val keeper = m.position == Position.GK
        val defender = m.position in listOf(Position.CB, Position.FB, Position.WB, Position.DM)
        val attacker = m.position in listOf(Position.AM, Position.WG, Position.ST)
        val attrs = PlayerAttributes(
            shooting = if (keeper) 20 else if (defender) v-20 else v,
            passing = if (keeper) v-12 else v, dribbling = if (keeper) 25 else if (defender) v-7 else v,
            firstTouch = v, pace = if (keeper) v-24 else v, agility = v, stamina = v, strength = v,
            defending = if (attacker || keeper) v-24 else v, tactics = v, vision = v,
            setPieces = v-7, goalkeeping = if (keeper) v else 12
        )
        val age = m.age.takeIf { it > 0 } ?: 24
        val fee = bio.value.takeIf { it > 0 } ?: (v.toLong() * v * 50)
        val last = m.name.substringAfterLast(' ')
        val provider = if (m.id.startsWith("ESPN_")) "ESPN • 2026" else "Transfermarkt • 2026/27"
        val source = "$provider • Reyting, maaş ve eksik bilgiler simülasyon"
        val featuredPlayer = featured[m.id]
        if (featuredPlayer != null) return featuredPlayer.copy(
            defaultClubId = club.id, defaultLeagueId = club.leagueId, currentClubDisplayName = club.name,
            age = age, kitNumber = m.kitNumber.takeIf { it > 0 } ?: featuredPlayer.kitNumber,
            marketValueEur = fee, contractEndYear = bio.contract.takeIf { it >= 2026 } ?: featuredPlayer.contractEndYear,
            verifiedSeasonSource = source
        )
        return RealPlayerPreset(
            id = m.id, firstName = m.name.substringBeforeLast(' ',m.name),
            lastName = if (' ' in m.name) last else "", birthDate = bio.birthday.ifBlank { "—" },
            age = age, nationality = bio.country.ifBlank { "—" }, birthCity = bio.city.ifBlank { "—" },
            primaryPosition = m.position, secondaryPositions = emptyList(),
            preferredFoot = when (bio.foot) { "left" -> PreferredFoot.LEFT; "both" -> PreferredFoot.BOTH; else -> PreferredFoot.RIGHT },
            heightCm = bio.height.takeIf { it in 140..225 } ?: 180, weightKg = 75,
            kitName = last.uppercase(), kitNumber = m.kitNumber.takeIf { it > 0 } ?: 99,
            defaultLeagueId = club.leagueId, defaultClubId = club.id, currentClubDisplayName = club.name,
            contractEndYear = bio.contract.takeIf { it >= 2026 } ?: 2027,
            weeklyWageEur = (fee / 650).coerceIn(150L, 450000L), marketValueEur = fee,
            potential = (v + (29-age).coerceIn(0,14)).coerceAtMost(97),
            attributes = attrs, appearance = PlayerAppearance(),
            careerSummary = "${club.country} • ${club.leagueName} • ${m.position.titleTr}",
            verifiedSeasonSource = source, archiveSeasons = emptyList()
        )
    }

    fun players(query: String): List<RealPlayerPreset> {
        val term = query.trim()
        val matches = if (term.isEmpty()) bios else bios.filter { b ->
            val club = byId.getValue(b.clubId)
            b.member.name.contains(term,true) || club.name.contains(term,true) ||
                club.leagueName.contains(term,true) || b.country.contains(term,true) ||
                b.member.position.titleTr.contains(term,true)
        }
        return object : AbstractList<RealPlayerPreset>() {
            override val size get() = matches.size
            override fun get(index: Int) = preset(matches[index])
        }
    }

    companion object {
        fun read(input: InputStream, existing: List<Club>, stars: List<RealPlayerPreset>): SeasonPack {
            val old = existing.associateBy { it.id }
            val leagues = mutableListOf<LeagueDefinition>()
            val clubs = mutableListOf<Club>()
            val logos = mutableMapOf<String,String>()
            val portraits = mutableMapOf<String,String>()
            val bios = mutableListOf<Bio>()
            var header = emptyList<String>()
            val members = mutableListOf<SquadMemberInfo>()
            fun commit() {
                if (header.isEmpty()) return
                require(members.isNotEmpty())
                val l = leagues.last()
                val id = header[1]
                val base = old[id]
                val name = if (l.country == "Türkiye" && base != null) base.name else header[3]
                val squad = members.sortedByDescending { it.overall }
                val strength = squad.take(11).map { it.overall }.average().roundToInt()
                val stadium = header[4].ifBlank { base?.stadiumName ?: "—" }
                val seats = header[5].toInt().takeIf { it > 0 } ?: base?.stadiumCapacity ?: 0
                val club = base?.copy(leagueId=l.id,leagueName=l.name,tier=l.tier,name=name,isDemoClub=false,
                    stadiumName=stadium,stadiumCapacity=seats,keySquadMembers=squad)
                    ?: Club(id, name, name.filter { it.isLetterOrDigit() }.take(3).uppercase(), l.country,
                        "—", l.id, l.name, l.tier, header[6], "#FFFFFF",
                        (strength-36).toLong() * (strength-36) * (strength-36) * 300,
                        ((strength-35)/10).coerceIn(1,5), strength, "—","4-2-3-1", stadium, seats,
                        keySquadMembers=squad, foundationYear=0)
                clubs.add(club)
                if (header[7].toInt()>0) logos[id] = header[2]
                members.clear()
                header = emptyList()
            }
            GZIPInputStream(input).bufferedReader().useLines { rows ->
                rows.forEach { row ->
                    val f = row.split('\t')
                    when(f[0]) {
                        "L" -> {
                            commit()
                            val tier = f[4].toInt()
                            leagues.add(LeagueDefinition(f[1],f[2],f[3],tier,"${f[3]} • $tier. kademe",tier>=4,"Transfermarkt • 2026/27", f.getOrElse(6) { "" }))
                        }
                        "C" -> { commit(); header = f }
                        "P" -> {
                            val value = f[9].toLong()
                            val age = f[5].toInt()
                            val rating = if (value>0) (45+log10(value/10000.0)*11).roundToInt().coerceIn(42,94)
                                else (65-4*leagues.last().tier-if (age<20) 4 else 0).coerceAtLeast(40)
                            val m = SquadMemberInfo(f[1],f[2],Position.valueOf(f[3]),f[4].toInt(),rating,age,f[6]=="1")
                            members.add(m)
                            if (f[10].isNotBlank()) portraits[m.id]=f[10]
                            bios.add(Bio(header[1],m,f[7],f[8].toInt(),value,f[11],f[12],f[13].toInt(),f[14]))
                        }
                        else -> error("Invalid season record")
                    }
                }
                commit()
            }
            require(clubs.isNotEmpty() && clubs.distinctBy { it.id }.size == clubs.size)
            val tier = clubs.associate { it.id to it.tier }
            val order = stars.mapIndexed { i,p -> p.id to i }.toMap()
            val sorted = bios.sortedBy { tier[it.clubId] }.distinctBy { it.member.id }.sortedWith(
                compareBy<Bio> { order[it.member.id] ?: Int.MAX_VALUE }.thenByDescending { it.value })
            return SeasonPack(leagues,clubs,logos,portraits,sorted,stars.associateBy { it.id })
        }
    }
}
