package com.example.data.seed

import com.example.data.model.AddressValue
import com.example.data.model.AnniversaryValue
import com.example.data.model.Contact
import com.example.data.model.ContactLabel
import com.example.data.model.Interaction
import com.example.data.model.InteractionType
import com.example.data.model.LabeledValue
import com.example.data.model.Reminder
import com.example.data.model.ReminderRecurrence
import com.example.data.model.UserRole
import com.example.data.model.WorkspaceMember
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

data class SeedBundle(
    val members: List<WorkspaceMember>,
    val labels: List<ContactLabel>,
    val contacts: List<Contact>,
    val interactions: List<Interaction>,
    val reminders: List<Reminder>,
)

object SeedData {
    const val OWNER_ID = "member-owner"
    private const val MAYA_ID = "member-maya"
    private const val TOM_ID = "member-tom"

    private fun isoOffsetDays(days: Long): String =
        Instant.now().plus(days, ChronoUnit.DAYS).toString()

    private fun dateOffsetDays(days: Long): String =
        LocalDate.now().plusDays(days).toString()

    private fun birthdayOffsetDays(days: Long, birthYear: Int): String {
        val d = LocalDate.now().plusDays(days)
        val m = d.monthValue.toString().padStart(2, '0')
        val day = d.dayOfMonth.toString().padStart(2, '0')
        return "$birthYear-$m-$day"
    }

    fun build(): SeedBundle {
        val now = LocalDate.now().atStartOfDay().toInstant(ZoneOffset.UTC).toString()

        val members = listOf(
            WorkspaceMember(
                id = OWNER_ID,
                name = "Alex Morgan",
                email = "alex.morgan@kinbook.local",
                role = UserRole.ADMIN,
                avatarColor = "#0B57D0",
                createdAt = now,
            ),
            WorkspaceMember(
                id = MAYA_ID,
                name = "Maya Lin",
                email = "maya.lin@household.local",
                role = UserRole.MEMBER,
                avatarColor = "#0F766E",
                createdAt = now,
            ),
            WorkspaceMember(
                id = TOM_ID,
                name = "Tom Berger",
                email = "tom.berger@studio.local",
                role = UserRole.MEMBER,
                avatarColor = "#7C3AED",
                createdAt = now,
            ),
        )

        val lblFamily = "label-family"
        val lblTeam = "label-team"
        val lblClients = "label-clients"
        val lblFriends = "label-friends"

        val labels = listOf(
            ContactLabel(lblFamily, "Family", "#146C2E", OWNER_ID, true, listOf(OWNER_ID, MAYA_ID), now),
            ContactLabel(lblTeam, "Product Team", "#0B57D0", OWNER_ID, true, listOf(OWNER_ID, TOM_ID), now),
            ContactLabel(lblClients, "Key Clients", "#B06000", OWNER_ID, false, listOf(OWNER_ID), now),
            ContactLabel(lblFriends, "Close Friends", "#6D28D9", OWNER_ID, false, listOf(OWNER_ID), now),
        )

        val cElena = "contact-elena"
        val cMarcus = "contact-marcus"
        val cAmara = "contact-amara"
        val cJulian = "contact-julian"
        val cSofia = "contact-sofia"
        val cDavid = "contact-david"
        val cHannah = "contact-hannah"
        val cNoah = "contact-noah"
        val cPriya = "contact-priya"
        val cElenaDup = "contact-elena-dup"
        val cMarcusDup = "contact-marcus-dup"
        val cTrashed = "contact-liam-trashed"
        val cSelf = "contact-self-alex"
        val cOther1 = "contact-other-hotel"
        val cOther2 = "contact-other-receipt"

        val contacts = listOf(
            // "Your info" / Calling Card self-profile
            Contact(
                id = cSelf,
                ownerId = OWNER_ID,
                firstName = "Alex",
                lastName = "Morgan",
                phoneticFirstName = "AL-eks",
                phoneticLastName = "MOR-gan",
                nickname = "Al",
                organization = "Kinbook Studio",
                department = "Product & Engineering",
                jobTitle = "Product Lead",
                phones = listOf(
                    LabeledValue("p-self-1", "Mobile", "+44 7700 900777"),
                    LabeledValue("p-self-2", "Work", "+44 20 7946 0901"),
                ),
                emails = listOf(
                    LabeledValue("e-self-1", "Work", "alex.morgan@kinbook.local"),
                    LabeledValue("e-self-2", "Home", "alex.personal@mail.example"),
                ),
                addresses = listOf(
                    AddressValue("a-self-1", "Work", "22 Redchurch Street", "London", "Greater London", "E2 7DP", "United Kingdom"),
                ),
                websites = listOf(
                    LabeledValue("w-self-1", "Website", "https://kinbook.example/alex"),
                ),
                birthday = "1991-06-14",
                customFields = listOf(
                    LabeledValue("cf-self-1", "Pronouns", "they/them"),
                    LabeledValue("cf-self-2", "Signal", "@alexm.42"),
                ),
                notes = "My Calling Card — choose which fields to include before sharing as vCard.",
                isSelfProfile = true,
                avatarColor = "#0B57D0",
                etag = "v-seed-self",
                createdAt = isoOffsetDays(-180),
                updatedAt = isoOffsetDays(-1),
            ),
            Contact(
                id = cElena,
                ownerId = OWNER_ID,
                firstName = "Elena",
                lastName = "Rostova",
                phoneticFirstName = "eh-LAY-nuh",
                phoneticLastName = "ross-TOH-vuh",
                nickname = "Lena",
                organization = "Nordic Freight Systems",
                department = "Global Logistics",
                jobTitle = "VP of Operations",
                phones = listOf(
                    LabeledValue("p-elena-1", "Mobile", "+44 20 7946 0821"),
                    LabeledValue("p-elena-2", "Work", "+44 20 7946 0104"),
                ),
                emails = listOf(LabeledValue("e-elena-1", "Work", "elena.rostova@nordicfreight.example")),
                addresses = listOf(
                    AddressValue("a-elena-1", "Work", "14 Bishopsgate", "London", "Greater London", "EC2N 4BQ", "United Kingdom"),
                ),
                websites = listOf(LabeledValue("w-elena-1", "Work", "https://nordicfreight.example")),
                birthday = birthdayOffsetDays(2, 1993),
                anniversaries = listOf(AnniversaryValue("an-elena-1", "Work Anniversary", birthdayOffsetDays(18, 2021))),
                relationships = listOf(LabeledValue("rel-elena-1", "Assistant", "Jonas Lind")),
                customFields = listOf(LabeledValue("cf-elena-1", "Time zone", "GMT / Europe/London")),
                notes = "Prefers concise morning check-ins. Planning Q1 logistics summit in Copenhagen.",
                labelIds = listOf(lblClients, lblTeam),
                starred = true,
                photoUrl = "res:avatar_elena_rostova",
                avatarColor = "#0B57D0",
                etag = "v-seed-elena",
                createdAt = isoOffsetDays(-90),
                updatedAt = isoOffsetDays(-1),
            ),
            Contact(
                id = cMarcus,
                ownerId = OWNER_ID,
                firstName = "Marcus",
                lastName = "Chen",
                organization = "Kinbook Studio",
                department = "Mobile Platform",
                jobTitle = "Staff Android Engineer",
                phones = listOf(LabeledValue("p-marcus-1", "Mobile", "+1 415 555 0194")),
                emails = listOf(
                    LabeledValue("e-marcus-1", "Work", "marcus.chen@kinbook.example"),
                    LabeledValue("e-marcus-2", "Home", "mchen.sf@mail.example"),
                ),
                addresses = listOf(
                    AddressValue("a-marcus-1", "Home", "742 Valencia St", "San Francisco", "CA", "94110", "United States"),
                ),
                birthday = birthdayOffsetDays(0, 1990),
                customFields = listOf(
                    LabeledValue("cf-marcus-1", "GitHub", "@marcuschen"),
                    LabeledValue("cf-marcus-2", "Dietary", "No peanuts"),
                ),
                notes = "Leading Material 3 Expressive motion polish and offline sync testing.",
                labelIds = listOf(lblTeam),
                starred = true,
                photoUrl = "res:avatar_marcus_chen",
                avatarColor = "#0F766E",
                etag = "v-seed-marcus",
                createdAt = isoOffsetDays(-120),
                updatedAt = isoOffsetDays(-2),
            ),
            Contact(
                id = cAmara,
                ownerId = OWNER_ID,
                firstName = "Amara",
                lastName = "Okafor",
                nickname = "Amy",
                organization = "Solstice Architecture",
                jobTitle = "Principal Architect",
                phones = listOf(LabeledValue("p-amara-1", "Mobile", "+44 7700 900412")),
                emails = listOf(LabeledValue("e-amara-1", "Work", "amara@solstice-arch.example")),
                websites = listOf(LabeledValue("w-amara-1", "Portfolio", "https://solstice-arch.example")),
                birthday = birthdayOffsetDays(9, 1996),
                anniversaries = listOf(AnniversaryValue("an-amara-1", "Wedding", birthdayOffsetDays(-6, 2022))),
                notes = "Loves pour-over coffee and architectural monographs. Send gallery invite next month.",
                labelIds = listOf(lblFriends, lblClients),
                starred = true,
                photoUrl = "res:avatar_amara_okafor",
                avatarColor = "#146C2E",
                createdAt = isoOffsetDays(-65),
                updatedAt = isoOffsetDays(-3),
            ),
            Contact(
                id = cJulian,
                ownerId = OWNER_ID,
                firstName = "Julian",
                lastName = "Weber",
                nickname = "Jules",
                organization = "Alpen Audio GmbH",
                jobTitle = "Acoustic Designer",
                phones = listOf(LabeledValue("p-julian-1", "Mobile", "+49 89 5550 2841")),
                emails = listOf(LabeledValue("e-julian-1", "Work", "julian.weber@alpenaudio.example")),
                addresses = listOf(
                    AddressValue("a-julian-1", "Work", "Maximilianstraße 35", "Munich", "Bavaria", "80539", "Germany"),
                ),
                birthday = birthdayOffsetDays(14, 1984),
                notes = "Visiting London late January. Interested in studio monitor feedback.",
                labelIds = listOf(lblClients),
                starred = false,
                photoUrl = "res:avatar_julian_weber",
                avatarColor = "#374151",
                createdAt = isoOffsetDays(-50),
                updatedAt = isoOffsetDays(-4),
            ),
            Contact(
                id = cSofia,
                ownerId = OWNER_ID,
                firstName = "Sofia",
                lastName = "Alvarez",
                nickname = "Sofi",
                organization = "Family",
                jobTitle = "Sister",
                phones = listOf(LabeledValue("p-sofia-1", "Mobile", "+34 612 555 883")),
                emails = listOf(LabeledValue("e-sofia-1", "Home", "sofia.alvarez@home.example")),
                birthday = birthdayOffsetDays(5, 1995),
                anniversaries = listOf(AnniversaryValue("an-sofia-1", "Housewarming", birthdayOffsetDays(22, 2024))),
                relationships = listOf(LabeledValue("rel-sofia-1", "Sister", "Alex Morgan")),
                notes = "Vegetarian dinner ideas for Sunday family gathering.",
                labelIds = listOf(lblFamily, lblFriends),
                starred = true,
                avatarColor = "#BE185D",
                etag = "v-seed-sofia",
                createdAt = isoOffsetDays(-200),
                updatedAt = isoOffsetDays(-2),
            ),
            Contact(
                id = cDavid,
                ownerId = OWNER_ID,
                firstName = "David",
                lastName = "Kowalski",
                organization = "Riverbend Pediatric Clinic",
                jobTitle = "Family Physician",
                phones = listOf(LabeledValue("p-david-1", "Clinic", "+44 20 7946 0332")),
                notes = "Annual checkup clinic hours: Mon–Fri 08:30 to 17:00.",
                labelIds = listOf(lblFamily),
                starred = false,
                avatarColor = "#0369A1",
                createdAt = isoOffsetDays(-140),
                updatedAt = isoOffsetDays(-10),
            ),
            Contact(
                id = cHannah,
                ownerId = OWNER_ID,
                firstName = "Hannah",
                lastName = "Lindqvist",
                organization = "Kinbook Studio",
                jobTitle = "Product Designer",
                phones = listOf(LabeledValue("p-hannah-1", "Mobile", "+46 70 555 0147")),
                emails = listOf(LabeledValue("e-hannah-1", "Work", "hannah@kinbook.example")),
                birthday = birthdayOffsetDays(-3, 1992),
                notes = "Owns typography and dark-mode contrast reviews.",
                labelIds = listOf(lblTeam),
                starred = false,
                avatarColor = "#6D28D9",
                createdAt = isoOffsetDays(-80),
                updatedAt = isoOffsetDays(-5),
            ),
            Contact(
                id = cNoah,
                ownerId = OWNER_ID,
                firstName = "Noah",
                lastName = "Patel",
                organization = "Greenway Bakery",
                jobTitle = "Founder",
                phones = listOf(LabeledValue("p-noah-1", "Mobile", "+44 7700 900118")),
                emails = listOf(LabeledValue("e-noah-1", "Work", "noah@greenwaybakery.example")),
                birthday = birthdayOffsetDays(26, 1988),
                notes = "Great sourdough catering for studio workshops.",
                labelIds = listOf(lblFriends),
                starred = false,
                avatarColor = "#B06000",
                createdAt = isoOffsetDays(-35),
                updatedAt = isoOffsetDays(-6),
            ),
            Contact(
                id = cPriya,
                ownerId = OWNER_ID,
                firstName = "Priya",
                lastName = "Nair",
                organization = "Harbor Legal",
                jobTitle = "Contract Counsel",
                emails = listOf(LabeledValue("e-priya-1", "Work", "priya.nair@harborlegal.example")),
                notes = "Missing phone number — ask during next contract review.",
                labelIds = listOf(lblClients),
                starred = false,
                avatarColor = "#0F766E",
                createdAt = isoOffsetDays(-25),
                updatedAt = isoOffsetDays(-7),
            ),
            // Duplicate #1 (matches Elena Rostova email & phone)
            Contact(
                id = cElenaDup,
                ownerId = OWNER_ID,
                firstName = "Elena",
                lastName = "Rostova",
                organization = "Nordic Freight",
                jobTitle = "Operations Lead",
                phones = listOf(LabeledValue("p-elenadup-1", "Mobile", "+442079460821")),
                emails = listOf(LabeledValue("e-elenadup-1", "Work", "elena.rostova@nordicfreight.example")),
                notes = "Imported from legacy conference badge list.",
                labelIds = listOf(lblClients),
                starred = false,
                avatarColor = "#1D4ED8",
                createdAt = isoOffsetDays(-14),
                updatedAt = isoOffsetDays(-14),
            ),
            // Duplicate #2 (matches Marcus Chen phone)
            Contact(
                id = cMarcusDup,
                ownerId = OWNER_ID,
                firstName = "M.",
                lastName = "Chen",
                nickname = "Marcus",
                phones = listOf(LabeledValue("p-marcusdup-1", "Mobile", "(415) 555-0194")),
                emails = listOf(LabeledValue("e-marcusdup-1", "Personal", "marcus.old@mail.example")),
                notes = "Old phone backup entry.",
                starred = false,
                avatarColor = "#475569",
                createdAt = isoOffsetDays(-40),
                updatedAt = isoOffsetDays(-40),
            ),
            // Trashed contact so Trash recovery works immediately
            Contact(
                id = cTrashed,
                ownerId = OWNER_ID,
                firstName = "Liam",
                lastName = "O’Connor",
                organization = "Former Vendor Co.",
                jobTitle = "Account Manager",
                phones = listOf(LabeledValue("p-liam-1", "Work", "+353 1 555 0129")),
                emails = listOf(LabeledValue("e-liam-1", "Work", "liam@formervendor.example")),
                notes = "Contract wrapped up last quarter.",
                avatarColor = "#64748B",
                trashedAt = isoOffsetDays(-3),
                etag = "v-seed-liam",
                createdAt = isoOffsetDays(-200),
                updatedAt = isoOffsetDays(-3),
            ),
            // "Other Contacts" — auto-saved interaction addresses separated from main book
            Contact(
                id = cOther1,
                ownerId = OWNER_ID,
                firstName = "Copenhagen Summit",
                lastName = "Events Desk",
                organization = "Hotel Nordisk",
                emails = listOf(LabeledValue("e-other-1", "Work", "events@hotelnordisk.example")),
                phones = listOf(LabeledValue("p-other-1", "Work", "+45 33 55 01 92")),
                notes = "Auto-saved from booking confirmation email.",
                isOtherContact = true,
                avatarColor = "#475569",
                etag = "v-seed-other1",
                createdAt = isoOffsetDays(-12),
                updatedAt = isoOffsetDays(-12),
            ),
            Contact(
                id = cOther2,
                ownerId = OWNER_ID,
                firstName = "Klara",
                lastName = "Novak",
                organization = "PrintShop Express",
                emails = listOf(LabeledValue("e-other-2", "Work", "klara.novak@printshop.example")),
                notes = "Replied once regarding brochure paper weight.",
                isOtherContact = true,
                avatarColor = "#0369A1",
                etag = "v-seed-other2",
                createdAt = isoOffsetDays(-8),
                updatedAt = isoOffsetDays(-8),
            ),
        )

        val interactions = listOf(
            Interaction("int-1", cElena, OWNER_ID, "Alex Morgan", InteractionType.CALL, "Confirmed Q1 shipping timeline and agreed to share the revised forecast PDF before Friday.", isoOffsetDays(-2)),
            Interaction("int-2", cElena, OWNER_ID, "Alex Morgan", InteractionType.MEETING, "Intro coffee in London — discussed multi-warehouse rollout and regional team handoffs.", isoOffsetDays(-16)),
            Interaction("int-3", cMarcus, OWNER_ID, "Alex Morgan", InteractionType.NOTE, "Shared updated swipe gesture curve specs for Android testing.", isoOffsetDays(-1)),
            Interaction("int-4", cAmara, OWNER_ID, "Alex Morgan", InteractionType.EMAIL, "Sent reference photos for the daylight studio renovation proposal.", isoOffsetDays(-5)),
            Interaction("int-5", cSofia, OWNER_ID, "Alex Morgan", InteractionType.MESSAGE, "Coordinated cake pickup and birthday dinner reservation for next week.", isoOffsetDays(-1)),
        )

        val reminders = listOf(
            Reminder("rem-1", cElena, OWNER_ID, "Send Q1 forecast summary", dateOffsetDays(-2), false, ReminderRecurrence.NONE, isoOffsetDays(-7), isoOffsetDays(-7)),
            Reminder("rem-2", cMarcus, OWNER_ID, "Wish happy birthday & review build", dateOffsetDays(0), false, ReminderRecurrence.NONE, isoOffsetDays(-3), isoOffsetDays(-3)),
            Reminder("rem-3", cAmara, OWNER_ID, "Monthly studio catch-up call", dateOffsetDays(4), false, ReminderRecurrence.MONTHLY, isoOffsetDays(-10), isoOffsetDays(-10)),
            Reminder("rem-4", cJulian, OWNER_ID, "Confirm London coffee date", dateOffsetDays(11), false, ReminderRecurrence.NONE, isoOffsetDays(-4), isoOffsetDays(-4)),
            Reminder("rem-5", cSofia, OWNER_ID, "Order birthday flowers", dateOffsetDays(2), false, ReminderRecurrence.YEARLY, isoOffsetDays(-5), isoOffsetDays(-5)),
        )

        return SeedBundle(members, labels, contacts, interactions, reminders)
    }
}
