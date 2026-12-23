package com.example.data

object PyqBank {

    val subjects = listOf(
        "All",
        "Polity",
        "History",
        "Geography",
        "Economy",
        "Environment",
        "Sci & Tech"
    )

    val yearRanges = listOf(
        "All (2001–2025)",
        "2021–2025",
        "2016–2020",
        "2011–2015",
        "2006–2010",
        "2001–2005"
    )

    val allQuestions: List<PyqQuestion> = listOf(
        PyqQuestion(
            id = "pyq_2025_01",
            year = 2025,
            subject = "Polity",
            difficulty = "Moderate",
            prompt = "Under the Constitution of India, which Schedule contains provisions regarding the allocation of seats in the Rajya Sabha to the States and Union Territories?",
            options = listOf("Third Schedule", "Fourth Schedule", "Fifth Schedule", "Seventh Schedule"),
            correctIndex = 1,
            explanation = "The Fourth Schedule deals with the allocation of seats in the Council of States (Rajya Sabha) to the States and the Union Territories (Delhi, Puducherry, and Jammu & Kashmir).",
            examTip = "Mnemonic: TEARS OF OLD PM — F (Fourth) = Form/Allocation of Rajya Sabha seats."
        ),
        PyqQuestion(
            id = "pyq_2024_01",
            year = 2024,
            subject = "Polity",
            difficulty = "Easy",
            prompt = "With reference to the Parliament of India, consider: 1. Prorogation terminates a sitting but not a session of the House. 2. Adjournment sine die is done by the presiding officer of the House. Which is/are correct?",
            options = listOf("1 only", "2 only", "Both 1 and 2", "Neither 1 nor 2"),
            correctIndex = 1,
            explanation = "Statement 1 is incorrect: Adjournment terminates a sitting (not a session), whereas Prorogation terminates both a sitting and a session. Statement 2 is correct: Adjournment sine die is terminating a sitting for an indefinite period by the presiding officer.",
            examTip = "Watch for classic UPSC swaps between 'adjournment' (presiding officer) and 'prorogation' (President)."
        ),
        PyqQuestion(
            id = "pyq_2024_02",
            year = 2024,
            subject = "Economy",
            difficulty = "Moderate",
            prompt = "In the context of Indian economy, 'Non-Fungible Tokens (NFTs)' and digital currencies like the e-Rupee differ primarily because:",
            options = listOf(
                "e-Rupee is divisible and interchangeable unit-for-unit as legal tender",
                "NFTs are issued exclusively by the Reserve Bank of India",
                "e-Rupee cannot be used for retail transactions",
                "NFTs pay a fixed annual sovereign coupon"
            ),
            correctIndex = 0,
            explanation = "CBDC (e-Rupee) is a fungible legal tender issued by the RBI where every unit holds identical value. NFTs are unique, indivisible cryptographic assets representing ownership of distinct digital or real items.",
            examTip = "RBI's CBDC pilot covers both Wholesale (CBDC-W) and Retail (CBDC-R) segments."
        ),
        PyqQuestion(
            id = "pyq_2023_01",
            year = 2023,
            subject = "Polity",
            difficulty = "Moderate",
            prompt = "In essence, what does 'Due Process of Law' mean?",
            options = listOf(
                "The principle of natural justice",
                "The procedure established by law",
                "Fair application of law",
                "Equality before law"
            ),
            correctIndex = 2,
            explanation = "UPSC 2023 officially accepted 'Fair application of law' (emphasizing substantive fairness, not just procedural compliance). Post-Maneka Gandhi (1978), Article 21 incorporates substantive due process alongside procedure established by law.",
            examTip = "Revise Maneka Gandhi vs Union of India (1978) for Prelims and GS II Mains."
        ),
        PyqQuestion(
            id = "pyq_2023_02",
            year = 2023,
            subject = "Environment",
            difficulty = "Moderate",
            prompt = "Which one of the following makes a tool with a stick to scrape insects from a hole in a tree or a log of wood?",
            options = listOf("Fishing cat", "Orangutan", "Otter", "Sloth bear"),
            correctIndex = 1,
            explanation = "Orangutans are famous for intelligent tool use, including modifying sticks to extract insects and honey from tree hollows and using broad leaves as umbrellas.",
            examTip = "Great apes (chimpanzees, bonobos, orangutans) repeatedly feature in UPSC ecology behavior questions."
        ),
        PyqQuestion(
            id = "pyq_2022_01",
            year = 2022,
            subject = "Economy",
            difficulty = "Moderate",
            prompt = "With reference to the Indian economy, what is the objective of 'Inflation-Indexed Bonds (IIBs)'?",
            options = listOf(
                "Government can reduce the coupon rates on its borrowing",
                "Provide protection to the investors from uncertainty regarding inflation",
                "Interest received and capital gains are completely tax-free",
                "Prevent foreign portfolio outflows permanently"
            ),
            correctIndex = 1,
            explanation = "IIBs protect both principal and coupon payments against inflation by indexing principal to a price index (CPI/WPI). Both interest and capital gains remain taxable under prevailing tax laws.",
            examTip = "Eliminate extreme words like 'completely' or 'permanently' in Economy statements."
        ),
        PyqQuestion(
            id = "pyq_2022_02",
            year = 2022,
            subject = "History",
            difficulty = "Easy",
            prompt = "In the Government of India Act 1919, the functions of Provincial Government were divided into 'Reserved' and 'Transferred' subjects. Which of the following was treated as a 'Reserved' subject?",
            options = listOf("Local Self-Government", "Public Health", "Police", "Education"),
            correctIndex = 2,
            explanation = "Under dyarchy introduced by the 1919 Act, vital areas like Police, Justice, Finance, and Land Revenue were 'Reserved' (administered by the Governor and Executive Council), while Education, Health, and Local Self-Government were 'Transferred'.",
            examTip = "Law, order, and money stayed with the British (Reserved); social welfare went to ministers (Transferred)."
        ),
        PyqQuestion(
            id = "pyq_2021_01",
            year = 2021,
            subject = "Polity",
            difficulty = "Easy",
            prompt = "What was the exact constitutional status of India on 26th January, 1950?",
            options = listOf(
                "A Democratic Republic",
                "A Sovereign Democratic Republic",
                "A Sovereign Secular Democratic Republic",
                "A Sovereign Socialist Secular Democratic Republic"
            ),
            correctIndex = 1,
            explanation = "On 26 January 1950, the Preamble described India as a 'Sovereign Democratic Republic'. The words 'Socialist', 'Secular', and 'Integrity' were added later by the 42nd Constitutional Amendment Act, 1976.",
            examTip = "42nd Amendment (1976) = 'Mini-Constitution'; remember SSI (Socialist, Secular, Integrity)."
        ),
        PyqQuestion(
            id = "pyq_2020_01",
            year = 2020,
            subject = "Geography",
            difficulty = "Moderate",
            prompt = "Siachen Glacier is situated to the:",
            options = listOf("East of Aksai Chin", "East of Leh", "North of Gilgit", "North of Nubra Valley"),
            correctIndex = 3,
            explanation = "Siachen Glacier lies in the eastern Karakoram range immediately north of the Nubra Valley, feeding the Nubra River which merges with the Shyok River.",
            examTip = "Map practice: Nubra Valley → Siachen → Saltoro Ridge → Shaksgam Valley."
        ),
        PyqQuestion(
            id = "pyq_2019_01",
            year = 2019,
            subject = "History",
            difficulty = "Moderate",
            prompt = "With reference to the British colonial rule in India, consider the 'Wood's Despatch' (1854). Which of the following was NOT recommended by it?",
            options = listOf(
                "Vernacular languages for primary schooling",
                "English as the medium for higher education",
                "Grants-in-aid system for private schools",
                "Abolition of female education initiatives"
            ),
            correctIndex = 3,
            explanation = "Wood's Despatch (1854), called the 'Magna Carta of English Education in India', explicitly promoted female education, vernacular primary schooling, English higher education, and grants-in-aid.",
            examTip = "It also led to the establishment of universities at Calcutta, Bombay, and Madras in 1857."
        ),
        PyqQuestion(
            id = "pyq_2018_01",
            year = 2018,
            subject = "Polity",
            difficulty = "Easy",
            prompt = "Which one of the following reflects the most appropriate relationship between law and liberty?",
            options = listOf(
                "If there are more laws, there is less liberty",
                "If there are no laws, there is no liberty",
                "If there is liberty, laws have to be made by the people",
                "If laws are changed too often, liberty is in danger"
            ),
            correctIndex = 1,
            explanation = "As John Locke famously noted, 'Where there is no law, there is no freedom.' Laws restrain arbitrary interference and protect each citizen's sphere of liberty.",
            examTip = "Conceptual polity questions appear every year alongside article-based questions."
        ),
        PyqQuestion(
            id = "pyq_2017_01",
            year = 2017,
            subject = "Environment",
            difficulty = "Easy",
            prompt = "If you want to see Gharials in their natural habitat, which one of the following is the best place to visit?",
            options = listOf("Bhitarkanika Mangroves", "Chambal River", "Pulicat Lake", "Deepor Beel"),
            correctIndex = 1,
            explanation = "The National Chambal Sanctuary along the Chambal River (tri-junction of MP, UP, and Rajasthan) harbors the largest viable wild population of the critically endangered Gharial.",
            examTip = "Bhitarkanika is famous for Saltwater Crocodiles and Olive Ridley turtles, not Gharials."
        ),
        PyqQuestion(
            id = "pyq_2016_01",
            year = 2016,
            subject = "Sci & Tech",
            difficulty = "Easy",
            prompt = "'Project Loon', sometimes seen in the news, is related to:",
            options = listOf(
                "Waste management technology",
                "Wireless communication technology",
                "Solar power production technology",
                "Water conservation technology"
            ),
            correctIndex = 1,
            explanation = "Project Loon used high-altitude helium balloons in the stratosphere to beam LTE wireless internet connectivity to rural and remote areas.",
            examTip = "Stratosphere is ideal for balloons because it is above most weather turbulence."
        ),
        PyqQuestion(
            id = "pyq_2015_01",
            year = 2015,
            subject = "Economy",
            difficulty = "Easy",
            prompt = "The term 'Goldilocks Scenario' is often used in economics to describe:",
            options = listOf(
                "High inflation with stagnant growth",
                "Steady economic growth with low inflation",
                "Rapid deflation during recession",
                "Hyperinflation driven by fiscal deficits"
            ),
            correctIndex = 1,
            explanation = "A Goldilocks economy is 'not too hot, not too cold' — moderate, sustainable GDP growth accompanied by benign inflation and stable interest rates.",
            examTip = "Contrast with Stagflation (high inflation + low/stagnant growth + high unemployment)."
        ),
        PyqQuestion(
            id = "pyq_2014_01",
            year = 2014,
            subject = "History",
            difficulty = "Easy",
            prompt = "The national motto of India, 'Satyameva Jayate', inscribed below the Emblem of India, is taken from:",
            options = listOf("Katha Upanishad", "Chandogya Upanishad", "Aitareya Upanishad", "Mundaka Upanishad"),
            correctIndex = 3,
            explanation = "'Satyameva Jayate' (Truth Alone Triumphs) comes from Mundaka Upanishad (3.1.6), part of the Atharvaveda tradition.",
            examTip = "Keep a quick table of key Upanishads: Katha (Nachiketa-Yama), Chandogya (Tat Tvam Asi), Mundaka (Satyameva Jayate)."
        ),
        PyqQuestion(
            id = "pyq_2013_01",
            year = 2013,
            subject = "Geography",
            difficulty = "Moderate",
            prompt = "Which one of the following pairs is correctly matched?",
            options = listOf(
                "Abyssinian Plateau : Arabia",
                "Atlas Mountains : North-Western Africa",
                "Guiana Highlands : South-Western Africa",
                "Okavango Basin : Patagonia"
            ),
            correctIndex = 1,
            explanation = "The Atlas Mountains stretch across Morocco, Algeria, and Tunisia in North-Western Africa. Abyssinian Plateau is in Ethiopia, Guiana Highlands in South America, and Okavango Basin in Southern Africa.",
            examTip = "Atlas mountains are young fold mountains formed by the collision of African and Eurasian plates."
        ),
        PyqQuestion(
            id = "pyq_2012_01",
            year = 2012,
            subject = "Polity",
            difficulty = "Easy",
            prompt = "Which of the following is the custodian of the Constitution of India?",
            options = listOf(
                "The President of India",
                "The Prime Minister of India",
                "The Lok Sabha Secretariat",
                "The Supreme Court of India"
            ),
            correctIndex = 3,
            explanation = "The Supreme Court of India is the guardian/custodian of the Constitution and the final interpreter of constitutional provisions, empowered through judicial review and Article 32.",
            examTip = "Do not confuse custodian of the Constitution (Supreme Court) with head of state (President)."
        ),
        PyqQuestion(
            id = "pyq_2011_01",
            year = 2011,
            subject = "Environment",
            difficulty = "Easy",
            prompt = "The 'Red Data Books' published by the International Union for Conservation of Nature (IUCN) contain lists of:",
            options = listOf(
                "Endemic plant species in biodiversity hotspots only",
                "Threatened plant and animal species",
                "Protected marine areas worldwide",
                "Sites of geological heritage"
            ),
            correctIndex = 1,
            explanation = "The IUCN Red List / Red Data Book documents the global conservation status of threatened plant, animal, and fungal species (Vulnerable, Endangered, Critically Endangered, etc.).",
            examTip = "IUCN HQ is in Gland, Switzerland — verify all 9 Red List categories."
        ),
        PyqQuestion(
            id = "pyq_2010_01",
            year = 2010,
            subject = "History",
            difficulty = "Moderate",
            prompt = "Who among the following was the President of the Indian National Congress during the famous Surat Split of 1907?",
            options = listOf("Dadabhai Naoroji", "Rash Behari Ghosh", "Gopal Krishna Gokhale", "Lala Lajpat Rai"),
            correctIndex = 1,
            explanation = "Rash Behari Ghosh presided over the 1907 Surat Session where Moderates and Extremists parted ways over the scope of Swadeshi and Boycott movements.",
            examTip = "Don't confuse Rash Behari Ghosh (Congress President 1907, 1908) with Rash Behari Bose (revolutionary, INA founder)."
        ),
        PyqQuestion(
            id = "pyq_2009_01",
            year = 2009,
            subject = "Geography",
            difficulty = "Easy",
            prompt = "In India, which one of the following states has the largest inland saline wetland?",
            options = listOf("Gujarat", "Haryana", "Madhya Pradesh", "Rajasthan"),
            correctIndex = 3,
            explanation = "Sambhar Salt Lake in Rajasthan is India's largest inland saline wetland and a designated Ramsar site supporting large flocks of migratory flamingos.",
            examTip = "Chilika (Odisha) is the largest coastal brackish lagoon; Sambhar (Rajasthan) is the largest inland saline lake."
        ),
        PyqQuestion(
            id = "pyq_2008_01",
            year = 2008,
            subject = "Sci & Tech",
            difficulty = "Easy",
            prompt = "For which one of the following is Satara well-known?",
            options = listOf("Thermal power plant", "Wind energy plant", "Hydro-electric project", "Nuclear power plant"),
            correctIndex = 1,
            explanation = "Satara district in Maharashtra (Vankusawade plateau) is widely known for one of India's earliest and largest wind energy farms.",
            examTip = "Key wind corridors in India: Muppandal (TN), Jaisalmer (RJ), Satara (MH), Kutch (GJ)."
        ),
        PyqQuestion(
            id = "pyq_2007_01",
            year = 2007,
            subject = "Polity",
            difficulty = "Easy",
            prompt = "Which Constitutional Amendment Act reduced the voting age in India from 21 years to 18 years?",
            options = listOf("42nd Amendment", "44th Amendment", "61st Amendment", "73rd Amendment"),
            correctIndex = 2,
            explanation = "The 61st Constitutional Amendment Act, 1988 (enforced in March 1989) amended Article 326 to lower the voting age from 21 to 18 years.",
            examTip = "Enacted during Prime Minister Rajiv Gandhi's tenure."
        ),
        PyqQuestion(
            id = "pyq_2006_01",
            year = 2006,
            subject = "History",
            difficulty = "Moderate",
            prompt = "The famous 'Allahabad Pillar Inscription' (Prayag Prashasti) provides detailed information about the reign of:",
            options = listOf("Chandragupta I", "Samudragupta", "Skandagupta", "Harshavardhana"),
            correctIndex = 1,
            explanation = "Composed in classical Sanskrit by court poet Harisena, the Prayag Prashasti celebrates the military conquests and policy of Samudragupta of the Gupta dynasty.",
            examTip = "The same pillar also carries inscriptions of Ashoka and Mughal Emperor Jahangir."
        ),
        PyqQuestion(
            id = "pyq_2005_01",
            year = 2005,
            subject = "Geography",
            difficulty = "Easy",
            prompt = "Which one of the following rivers originates near Amarkantak?",
            options = listOf("Damodar", "Mahanadi", "Narmada", "Tapi"),
            correctIndex = 2,
            explanation = "The Narmada (west-flowing) and the Son (north-east flowing) originate from the Amarkantak plateau in Madhya Pradesh, forming a radial drainage pattern.",
            examTip = "Amarkantak is the classic textbook example of radial drainage in Indian geography."
        ),
        PyqQuestion(
            id = "pyq_2004_01",
            year = 2004,
            subject = "Economy",
            difficulty = "Easy",
            prompt = "With reference to the Indian economy, 'Gilt-Edged Securities' refer to:",
            options = listOf(
                "Shares of blue-chip private IT companies",
                "Government securities (G-Secs)",
                "Corporate junk bonds",
                "Export credit notes issued by banks"
            ),
            correctIndex = 1,
            explanation = "Gilt-edged securities are high-grade government bonds (G-Secs) backed by sovereign credit, carrying virtually zero default risk.",
            examTip = "RBI manages the G-Sec market through e-Kuber and the Retail Direct Scheme."
        ),
        PyqQuestion(
            id = "pyq_2003_01",
            year = 2003,
            subject = "Sci & Tech",
            difficulty = "Moderate",
            prompt = "Which of the following is used in pencils as the writing core?",
            options = listOf("Silicon", "Graphite", "Charcoal", "Phosphorus"),
            correctIndex = 1,
            explanation = "Pencil 'lead' is actually a mixture of graphite (an allotrope of carbon with weak van der Waals forces between layers) and clay, not elemental lead.",
            examTip = "Graphite conducts electricity because of delocalized pi-electrons between hexagonal sheets."
        ),
        PyqQuestion(
            id = "pyq_2002_01",
            year = 2002,
            subject = "Polity",
            difficulty = "Easy",
            prompt = "The concept of 'Directive Principles of State Policy' (DPSP) in the Indian Constitution was borrowed from the Constitution of:",
            options = listOf("Canada", "Ireland", "Australia", "United States"),
            correctIndex = 1,
            explanation = "India adopted DPSPs (Part IV, Articles 36–51) from the Irish Constitution of 1937, which itself drew inspiration from the Spanish Constitution.",
            examTip = "Remember: DPSPs are non-justiciable but fundamental in the governance of the country (Article 37)."
        ),
        PyqQuestion(
            id = "pyq_2001_01",
            year = 2001,
            subject = "History",
            difficulty = "Easy",
            prompt = "Which of the following Harappan sites was famous for its advanced tidal dockyard?",
            options = listOf("Kalibangan", "Lothal", "Dholavira", "Rakhigarhi"),
            correctIndex = 1,
            explanation = "Lothal (in modern Gujarat, along the Bhogava river) featured an engineered burnt-brick tidal dockyard linking the Indus Valley Civilization with maritime trade to Mesopotamia.",
            examTip = "Kalibangan = ploughed field & fire altars; Dholavira = three-tier city & giant water reservoirs."
        )
    )

    fun getDailyDrill(daySeed: Int, count: Int = 5): List<PyqQuestion> {
        val size = allQuestions.size
        if (size <= count) return allQuestions
        val start = ((daySeed % size) + size) % size
        return (0 until count).map { offset ->
            allQuestions[(start + offset * 3) % size]
        }
    }

    fun filter(subject: String, yearRange: String): List<PyqQuestion> {
        return allQuestions.filter { q ->
            val subjectOk = subject == "All" || q.subject == subject
            val yearOk = when (yearRange) {
                "2021–2025" -> q.year in 2021..2025
                "2016–2020" -> q.year in 2016..2020
                "2011–2015" -> q.year in 2011..2015
                "2006–2010" -> q.year in 2006..2010
                "2001–2005" -> q.year in 2001..2005
                else -> true
            }
            subjectOk && yearOk
        }
    }
}
