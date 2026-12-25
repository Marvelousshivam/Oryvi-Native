package space.oryvi.core

class Source(val title: String, val url: String)
class Section(val title: String, val text: String = "", val points: List<String> = emptyList())
class Article(
    val id: String, val title: String, val line: String, val sections: List<Section>,
    /** Reasons to talk to a doctor. */
    val doctor: List<String>, val sources: List<Source>,
    /** Reasons not to wait. */
    val urgent: String? = null,
)

/** Health pages kept inside the app, so reading one tells nobody anything. Every fact comes from the sources listed with it. */
object Learn {
    private val awhs = Source("Apple Women's Health Study: cycles by age and PCOS (2025)", "https://pmc.ncbi.nlm.nih.gov/articles/PMC12915291")

    val articles = listOf(
        Article(
            "pmos", "PMOS, also called PCOS", "Long gaps, wide swings, and what to keep an eye on",
            listOf(
                Section("What it is", "A common hormone condition that affects about 1 in 8 women. Until May 2026 it was called PCOS. The new name stands for polyendocrine metabolic ovarian syndrome, because it involves several hormones and how the body uses energy, and isn't really about cysts."),
                Section("Common signs", points = listOf("Irregular periods, or long gaps between them", "Extra hair on the face or body, or thinning hair", "Acne and oily skin", "Weight gain, or trouble losing weight", "Tiredness, low mood or anxiety", "Difficulty getting pregnant")),
                Section("", "Many other things cause the same signs, and some people with PMOS have none. Only a doctor can tell, usually with blood tests and sometimes a scan."),
                Section("How cycles differ", "In a study of nearly 19,000 cycles from people with PMOS, the average was 31 to 36 days, depending on age. One person's own cycles often moved 8 to 11 days either side of their average. For people without it, 6 to 7 days was usual before age 45."),
                Section("What Oryvi does differently", "Add PMOS under Settings, About you, and Oryvi starts from those longer cycles, shows wider ranges, and is slower to call you late or assume you forgot to log."),
                Section("Extra care", "PMOS can raise the chance of type 2 diabetes, high blood pressure, heart disease and womb cancer. Regular check-ups lower those risks. Ask your doctor which checks you need and how often. Treatment can help with periods, skin, hair and fertility."),
            ),
            listOf("You think you might have PMOS", "You have fewer than 4 periods a year", "Your symptoms get in the way of daily life"),
            listOf(
                Source("NHS: PMOS", "https://www.nhs.uk/conditions/polyendocrine-metabolic-ovarian-syndrome-pmos/"), Source("Endocrine Society: the new name (2026)", "https://www.endocrine.org/news-and-advocacy/news-room/2026/pcos-name-change"),
                Source("HSE Ireland: PMOS", "https://www.hse.ie/conditions/polyendocrine-metabolic-ovarian-syndrome-pmos/"), awhs,
            ),
        ),
        Article(
            "pain", "Period pain and endometriosis", "When cramps are more than cramps",
            listOf(
                Section("What endometriosis is", "Tissue like the lining of the womb grows in other places, often around the ovaries. It can cause a lot of pain, and it often takes years to be recognised."),
                Section("Common signs", points = listOf("Period pain that stops you doing normal things", "Pain low in the belly or back, sometimes between periods too", "Pain during or after sex", "Pain when you pee or poo during your period", "Heavy periods", "Feeling very tired", "Difficulty getting pregnant")),
                Section("What helps your doctor", "A record of when it hurts and how much. In Oryvi, score your pain from 0 to 10 when you log a day. The PDF summary counts the bad days for you."),
            ),
            listOf("Pain regularly stops you working, studying or doing things you enjoy", "Painkillers don't touch it", "You have any of the signs above"),
            listOf(Source("WHO: endometriosis", "https://www.who.int/news-room/fact-sheets/detail/endometriosis"), Source("HSE Ireland: symptoms", "https://www.hse.ie/conditions/endometriosis/symptoms/"), Source("NHS Essex: endometriosis", "https://www.essex.icb.nhs.uk/health/womens-health/endometriosis/"), Source("Royal College of Nursing fact sheet", "https://rcn.org.uk/-/media/Royal-College-Of-Nursing/Documents/Publications/2024/November/011-851.pdf")),
        ),
        Article(
            "heavy", "Heavy periods", "How much is a lot, and what can cause it",
            listOf(
                Section("Signs a period is heavy", points = listOf("Changing a pad or tampon every 1 to 2 hours", "Using two kinds of protection together", "Bleeding for more than 7 days", "Passing clots bigger than about 2.5 cm", "Bleeding through to clothes or bedding", "Feeling tired or short of breath a lot")),
                Section("Why it matters", "Losing a lot of blood can leave you low on iron, which makes you tired. A blood test can check, and there are good treatments."),
                Section("What can cause it", "Often no cause is found. Fibroids, endometriosis, PMOS, an underactive thyroid and bleeding disorders are all possible."),
            ),
            listOf("Heavy periods affect your life, or have gone on for a while", "You have severe pain as well", "You bleed between periods or after sex"),
            listOf(Source("NHS: heavy periods", "https://www.nhs.uk/conditions/heavy-periods/"), Source("CDC: heavy menstrual bleeding", "https://www.cdc.gov/female-blood-disorders/about/heavy-menstrual-bleeding.html"), Source("nidirect: heavy periods", "https://www.nidirect.gov.uk/conditions/heavy-periods")),
            "Soaking through a pad or tampon every hour for several hours needs medical help the same day.",
        ),
        Article(
            "pmdd", "PMS and PMDD", "When the days before a period are the hardest",
            listOf(
                Section("PMS", "Most people notice something in the weeks before a period: mood swings, tiredness, bloating, sore breasts, headaches or cravings."),
                Section("PMDD", "A much stronger form. It usually starts 1 or 2 weeks before a period and eases a few days after it begins. It can bring deep sadness, anxiety, anger or hopelessness, and make work and relationships hard. It's a real condition with real treatments."),
                Section("What helps your doctor", "A diary over at least 2 cycles is one of the main ways it's recognised. Log your mood and symptoms, then look under Patterns to see what comes back before each period."),
            ),
            listOf("Symptoms before your period affect your daily life", "You think you may have PMDD"),
            listOf(Source("NHS: PMDD", "https://www.nhs.uk/conditions/pmdd-premenstrual-dysphoric-disorder/"), Source("NHS: PMS", "https://www.nhs.uk/conditions/pre-menstrual-syndrome/")),
            "If you ever feel you can't keep yourself safe, don't wait for an appointment. Call your local emergency number or go to a hospital, and tell someone near you.",
        ),
        Article(
            "thyroid", "Thyroid and periods", "A small gland that can shift your cycle",
            listOf(
                Section("The link", "The thyroid sits in your neck and sets the pace for much of your body. When it makes too much or too little hormone, periods can become irregular. An underactive thyroid can also make them heavier, along with tiredness, weight gain and low mood."),
                Section("Finding out", "It's a less common reason for irregular periods, and a blood test can check for it."),
                Section("In Oryvi", "Predictions stay the same if you add a thyroid condition, because we found no good figures to base a change on. If your cycles swing a lot, choose \"Varies a lot\" in Settings."),
            ),
            listOf("Your periods change and you also feel unusually tired, or your weight changes without a reason"),
            listOf(Source("nidirect: irregular periods", "https://www.nidirect.gov.uk/conditions/irregular-periods"), Source("nidirect: heavy periods", "https://www.nidirect.gov.uk/conditions/heavy-periods")),
        ),
        Article(
            "perimenopause", "Perimenopause", "The years when periods start to change",
            listOf(
                Section("What it is", "The time before periods stop for good. Menopause itself is reached after 12 months without a period, usually between 45 and 55."),
                Section("What changes", "Often the first sign is your periods: closer together or further apart, lighter or heavier. Hot flushes, poor sleep, low mood and trouble concentrating are common too."),
                Section("In Oryvi", "Choose Perimenopause under Right now in Settings, and your ranges get wider to match."),
            ),
            listOf("You're under 45 and your periods stop or become irregular", "Symptoms are hard to live with", "You bleed again after 12 months without a period, even once"),
            listOf(Source("NHS: menopause and perimenopause", "https://www.nhs.uk/conditions/menopause/"), Source("Australian Government: getting help", "https://www.health.gov.au/perimenopause/management-and-support/getting-help")),
        ),
        Article(
            "products", "Using period products safely", "How often to change them, and one rare danger",
            listOf(
                Section("Tampons", "Change every 4 to 8 hours, and never leave one in for longer than 8. Use the lowest absorbency that works for you."),
                Section("Cups", "Empty a cup at least every 12 hours, or sooner if its instructions say so."),
                Section("Toxic shock syndrome", "Rare, but serious. It's linked to tampons left in too long."),
            ),
            listOf("Putting in or wearing a product hurts"),
            listOf(Source("FDA: tampons", "https://www.fda.gov/medical-devices/menstrual-product-options-facts-and-safe-use/tampons"), Source("American Academy of Pediatrics: period products", "https://www.healthychildren.org/English/ages-stages/teen/Pages/Tampon-Safety-and-Toxic-Shock-Syndrome.aspx")),
            "A sudden high fever, a rash like sunburn, vomiting, diarrhoea, dizziness or fainting while using a tampon or cup: take it out and get medical help straight away.",
        ),
        Article(
            "typical", "What counts as typical", "Most cycles aren't 28 days",
            listOf(
                Section("Length", "In a study of more than 165,000 cycles, half ran between 26 and 30 days, and 9 in 10 between 22 and 38. Yours can sit anywhere in there and be fine."),
                Section("It changes with age", "Cycles tend to be longest and least predictable in the first years and again after 45. They are usually steadiest between 35 and 39."),
                Section("How Oryvi predicts", "It starts from published averages for your age and moves towards your own cycles as you log. It gives a range because no one can know the exact day."),
            ),
            listOf("Your cycles are usually shorter than 21 days or longer than 35, a few years after your first period", "Your periods stop and you don't know why"),
            listOf(Source("Li and others, npj Digital Medicine (2023)", "https://pmc.ncbi.nlm.nih.gov/articles/PMC10226714/"), Source("International PCOS guideline (2023), irregular cycles", "https://pmc.ncbi.nlm.nih.gov/articles/PMC10505534/")),
        ),
        Article(
            "cramps", "Easing period cramps", "Small things that help, and when to ask for more",
            listOf(
                Section("Why it hurts", "The womb tightens during a period, and that can cause pain in your belly, back and thighs. It usually lasts up to 3 days."),
                Section("Things to try", points = listOf("A heat pad or a hot water bottle wrapped in a towel", "A warm bath or shower", "Massaging your belly and back", "Gentle movement, like walking, yoga, swimming or cycling", "Paracetamol or ibuprofen, following the leaflet")),
                Section("Before taking ibuprofen", "Check with a pharmacist or doctor first if you might be pregnant, have asthma or a stomach ulcer, have a heart, liver or kidney condition, or take other medicines. Don't take it if ibuprofen or aspirin has ever given you an allergic reaction."),
            ),
            listOf("Your periods get more painful, heavier or irregular", "Pain stops you doing your usual things", "It hurts during sex, or when you pee or poo", "You bleed between periods"),
            listOf(Source("NHS: period pain", "https://www.nhs.uk/symptoms/period-pain/"), Source("NHS: who can take ibuprofen", "https://www.nhs.uk/medicines/ibuprofen-for-adults/who-can-and-cannot-take-ibuprofen/")),
            "If the pain is severe or worse than usual and painkillers haven't helped, get medical help the same day.",
        ),
        Article(
            "first", "Your first periods", "What to expect, and why they're all over the place",
            listOf(
                Section("When they start", "Often around age 12, but anywhere from 8 to 17 happens. It's usually about 2 years after your breasts begin to grow."),
                Section("What it's like", "Not a sudden gush. The first sign is often a reddish-brown stain on your underwear. A whole period is about 1 to 5 tablespoons of blood."),
                Section("Why they jump around", "The first ones can be short, and it can take a while before they settle. Oryvi's ranges are wide at this age for that reason."),
                Section("It's nothing to hide", "Periods are an ordinary part of growing up, and you can talk about them with anyone you trust. If you start at school, a teacher, a nurse or a friend will usually have a pad. Keeping one in your bag helps too."),
            ),
            listOf("You're 15 and haven't had a period", "You're 13 and see no signs of puberty yet", "Periods hurt so much that you miss school"),
            listOf(Source("NHS: starting periods", "https://www.nhs.uk/conditions/periods/starting-periods/"), Source("NHS: period pain", "https://www.nhs.uk/symptoms/period-pain/")),
        ),
        Article(
            "late", "Late or missed periods", "Common reasons, and when to test",
            listOf(
                Section("Common reasons", points = listOf("Pregnancy", "Stress", "Sudden weight loss, or being overweight", "A lot of exercise", "Some hormonal birth control", "Breastfeeding", "Perimenopause", "PMOS, a thyroid condition or diabetes")),
                Section("Sometimes there's no reason", "Cycles come early or late now and then, and that can be normal for you."),
                Section("Taking a pregnancy test", "Most tests work from the first day of a missed period. If you don't know when it was due, wait until 21 days after you last had unprotected sex. A positive result is almost always right. A negative one is less certain, so test again a few days later if your period still hasn't come."),
            ),
            listOf("You've missed 3 periods in a row", "Your periods have become irregular", "You've missed one and notice other changes, like weight change, tiredness or more facial hair", "Two tests are negative and your period still hasn't come"),
            listOf(Source("NHS: missed or late periods", "https://www.nhs.uk/symptoms/missed-or-late-periods/"), Source("NHS: doing a pregnancy test", "https://www.nhs.uk/pregnancy/trying-for-a-baby/doing-a-pregnancy-test/")),
        ),
        Article(
            "discharge", "Discharge: what's usual", "Your body cleaning itself, most of the time",
            listOf(
                Section("Usually fine", "Clear or white, sticky or slippery, and without a strong smell. How much there is varies. Around ovulation it's often clearer and stretchy, a bit like raw egg white."),
                Section("Worth checking", points = listOf("A fishy smell", "Thick and white, like cottage cheese", "Green, yellow or frothy", "Itching or soreness", "Pain low in your belly, or when you pee")),
                Section("", "These can be signs of an infection. Most are easy to treat, but different ones need different medicine, so it's better to ask than to guess."),
                Section("Looking after yourself", "Wash only the skin outside, with warm water and mild, unscented soap. Skip perfumed washes, wipes and sprays, and don't wash inside."),
            ),
            listOf("The colour, smell or texture changes", "There's much more than usual", "You bleed between periods or after sex"),
            listOf(Source("NHS: vaginal discharge", "https://www.nhs.uk/symptoms/vaginal-discharge/"), Source("NHS: fertility in the cycle", "https://www.nhs.uk/conditions/periods/fertility-in-the-menstrual-cycle/")),
        ),
        Article(
            "ovulation", "Ovulation and fertile days", "A short window that's hard to pin down",
            listOf(
                Section("What happens", "Once a cycle, an ovary usually releases one egg. That tends to be 10 to 16 days before the next period, not always on day 14."),
                Section("Why the days before count", "Sperm can live inside the body for up to 7 days, so sex several days before ovulation can lead to pregnancy. It's possible soon after a period too, if you ovulate early."),
                Section("Finding it", "Ovulation tests look for the hormone rise that comes just before. Waking temperature goes up a little afterwards, but not clearly in every cycle. You can log both in Oryvi, and your next period gets easier to predict."),
                Section("Not birth control", "Counting days misses too often to prevent pregnancy, and Oryvi isn't made for it. A pharmacist or doctor can go through methods that work."),
            ),
            listOf("You've been trying to get pregnant for a year, or for 6 months if you're 35 or older. Don't wait if your periods are irregular", "You think you may not be ovulating"),
            listOf(Source("NHS: fertility in the cycle", "https://www.nhs.uk/conditions/periods/fertility-in-the-menstrual-cycle/"), Source("Zhu and others, temperature and ovulation (2021)", "https://pmc.ncbi.nlm.nih.gov/articles/PMC8238491"), Source("CDC: infertility", "https://www.cdc.gov/reproductive-health/infertility-faq/index.html")),
        ),
        Article(
            "iron", "Periods and low iron", "Tired all the time? It can be more than sleep",
            listOf(
                Section("The link", "Blood carries iron, and heavy periods are a very common reason for running low."),
                Section("Common signs", points = listOf("Tiredness", "Shortness of breath", "A heartbeat you can feel", "Paler skin than usual", "Headaches")),
                Section("Finding out", "A simple blood test can tell. If iron is low, tablets usually help, and heavy periods can be treated too."),
                Section("Food with iron", "Dark leafy greens, beans and lentils, dried fruit, meat, and cereals or bread with added iron. A lot of tea, coffee or milk makes iron harder to take in."),
                Section("A warning about tablets", "Ask for a blood test before taking iron tablets. Keep them away from children, because too much iron can kill a young child."),
            ),
            listOf("You have these signs, whether or not your periods are heavy", "Your periods are heavy and you feel tired a lot"),
            listOf(Source("NHS: iron deficiency anaemia", "https://www.nhs.uk/conditions/iron-deficiency-anaemia/"), Source("NHS: heavy periods", "https://www.nhs.uk/conditions/heavy-periods/")),
        ),
    )

    operator fun get(id: String): Article? = articles.firstOrNull { it.id == id }

    private fun forCondition(c: Condition) = when (c) {
        Condition.Pmos -> "pmos"; Condition.Endometriosis -> "pain"; Condition.Fibroids -> "heavy"; Condition.Thyroid -> "thyroid"; Condition.Pmdd -> "pmdd"
    }

    /** The page most worth offering now, from what the person told us or what their logs show. Never a guess at a diagnosis. */
    fun suggest(s: CycleSettings, state: CycleState?, note: Note?): Article? = get(
        when {
            note is Note.StrongPain -> "pain"
            state?.timing is Timing.Late && s.situation.hasPhases -> "late"
            note is Note.LongPeriod -> "heavy"
            note is Note.FewPeriods && s.hasPmos -> "pmos"
            s.conditions.isNotEmpty() -> forCondition(s.conditions.min())
            s.situation == Situation.Perimenopause -> "perimenopause"
            note != null -> "typical"
            s.age == AgeBand.Under18 -> "first"
            state?.phase == Phase.Menstrual -> "cramps"
            state?.phase == Phase.Ovulation -> "ovulation"
            else -> "typical"
        },
    )

    private fun first(s: CycleSettings) = s.conditions.sorted().map(::forCondition) + listOfNotNull("perimenopause".takeIf { s.situation == Situation.Perimenopause }, "first".takeIf { s.age == AgeBand.Under18 }, "ovulation".takeIf { s.goal == Goal.Conceive })
    /** Pages picked by what the person has told Oryvi. Empty when they've told it nothing that points to one. */
    fun fitting(s: CycleSettings): List<Article> = first(s).distinct().mapNotNull { id -> articles.find { it.id == id } }
    /** Every page, with the ones that fit this person first. */
    fun ordered(s: CycleSettings): List<Article> = first(s).let { f -> articles.sortedBy { a -> f.indexOf(a.id).let { if (it < 0) f.size else it } } }
}
