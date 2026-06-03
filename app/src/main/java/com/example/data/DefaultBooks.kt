package com.example.data

object DefaultBooks {
    val list = listOf(
        Book(
            id = 1,
            title = "Meditations",
            author = "Marcus Aurelius",
            totalPages = 24, // High-level simulated page size for this text
            currentPage = 3,
            lastReadDate = System.currentTimeMillis() - 3600000, // 1 hour ago
            estimateTimeRemainingMinutes = 45,
            coverColorHex = "#D4AF37", // Amber / Luxurious gold
            category = "Philosophy",
            language = "English",
            isFavorite = true,
            description = "Written in Greek by the only Roman emperor who was also a philosopher, without any view to publication, Marcus Aurelius' Meditations offer a remarkable series of challenging spiritual reflections and exercises developed as the emperor struggled to understand himself and make sense of the universe.",
            content = """
CHAPTER 1: ON REASON AND HUMAN DUTY
1. From my grandfather Verus I learned good morals and the government of my temper.
2. From the reputation and memory of my father, I learned modesty and a manly character.
3. From my mother, piety and beneficence, and abstinence, not only from evil deeds, but even from evil thoughts; and further, simplicity in my way of living, far removed from the habits of the rich.
4. If a man has reason inside him, he should use it to understand nature. We are made for cooperation, like feet, like hands, like the rows of the upper and lower teeth. To act against one another then is contrary to nature; and it is acting against one another to be vexed and to turn away from our fellow men.
5. In the mind of one who is chastened and purified, you will find no corrupt matter, nor impurity, nor any sore skinned over. Nor is his life incomplete when fate overtakes him.
6. The stoic soul is like a sphere, always in perfect sync with the cosmos. No external storm can bend its inner geometry.

CHAPTER 2: OF SELF-DISCIPLINE AND THE NATURE OF EVIL
1. Begin the morning by saying to thyself: I shall meet with the busybody, the ungrateful, arrogant, deceitful, envious, unsocial. All these things happen to them by reason of their ignorance of what is good and evil.
2. But I who have seen the nature of the good that it is beautiful, and of the bad that it is ugly, can neither be injured by any of them, for no one can fix on me what is ugly, nor can I be angry with my kinsman, nor hate him.
3. Every hour, focus your mind like a Roman and a man on performing the task at hand with precise and simple dignity, with feeling of affection, and freedom, and justice, and to give yourself relief from all other thoughts.
4. Karma and fate weave all external things into a single tapestry. Therefore, receive with simplicity and let go with grace.

CHAPTER 3: THE PASSING TIME AND THE COSMIC TAPESTRY
1. We must contemplate not only that our life is daily wasting away and a smaller part of it is left, but also that if a man should live longer, it is quite uncertain whether his understanding will still continue sufficient for the comprehension of things.
2. Do not waste the remainder of thy life in thoughts about others, when thou dost not refer thy thoughts to some object of common utility. For thou losest the opportunity of doing something else when thou hast such thoughts as these.
3. To the stoic, death is nothing but a natural operation, and if any one is afraid of a natural operation, he is a child.
4. Keep yourself simple, good, pure, serious, free from affectation, a friend of justice, a worshipper of the gods, kind, affectionate, strenuous in all proper acts. Revere the gods and help men. Life is short. There is only one fruit of this earthly life: a pious disposition and social acts.
            """.trimIndent()
        ),
        Book(
            id = 2,
            title = "Beyond Good and Evil",
            author = "Friedrich Nietzsche",
            totalPages = 32,
            currentPage = 1,
            lastReadDate = System.currentTimeMillis() - 86400000, // 1 day ago
            estimateTimeRemainingMinutes = 80,
            coverColorHex = "#8B0000", // Noble deep red / crimson
            category = "Philosophy",
            language = "English",
            isFavorite = false,
            description = "Beyond Good and Evil confirms Nietzsche's position as the towering European philosopher of his age. The work dramatically rejects traditional morality in favor of the 'will to power', perspective, and creative individualism.",
            content = """
CHAPTER 1: PREJUDICES OF PHILOSOPHERS
1. The Will to Truth, which is to tempt us to many a hazardous enterprise, this famous Truthfulness of which all philosophers have hitherto spoken with respect—what questions has this Will to Truth not laid before us! What strange, perplexing, questionable questions!
2. We inquired about the value of this Will. Granted that we want truth: why not rather untruth? And uncertainty? Even ignorance? The problem of the value of truth presented itself before us, or was it we who presented ourselves before the problem? Who of us is Oedipus here? Who the Sphinx?
3. It has gradually become clear to me what every great philosophy up till now has been: namely, the personal confession of its author, and a species of involuntary and unconscious memoir.
4. The strange systematic rigor of modern thinkers is but a shadow cast by their unacknowledged biases. Let us look beneath their structures for the raw, pulsing will to power that drives every metaphysical claim.
5. Perspective is the fundamental condition of all life. There are no absolute moral facts; there is only a moral interpretation of phenomena.

CHAPTER 2: THE FREE SPIRIT
1. O philosopher, are you seeking the absolute? Beware the quiet corners where thoughts go to die in comfort. The free spirit must go into the wilderness, where the winds of skepticism blow.
2. To understand the world, one must not align with the mob. The will is not a simple executive power, but a complex state of commanding and obeying.
3. Every high culture has arisen from the recognition of path-breaking individuals who dared to transcend the herd.
4. Let us be honest with ourselves: we are the first generation of thinkers who possess the courage to hold doubts without losing our step.
            """.trimIndent()
        ),
        Book(
            id = 3,
            title = "The Art of War",
            author = "Sun Tzu",
            totalPages = 15,
            currentPage = 0,
            lastReadDate = System.currentTimeMillis() - 172800000, // 2 days ago
            estimateTimeRemainingMinutes = 30,
            coverColorHex = "#2E5894", // Prussian blue
            category = "History",
            language = "English",
            isFavorite = true,
            description = "The Art of War is an ancient Chinese military treatise dating from the Late Spring and Autumn Period. The work, which is attributed to the ancient Chinese military strategist Sun Tzu, is composed of 13 chapters, each devoted to an aspect of warfare.",
            content = """
CHAPTER 1: LAYING PLANS
1. Sun Tzu said: The art of war is of vital importance to the State. It is a matter of life and death, a road either to safety or to ruin. Hence it is a subject of inquiry which can on no account be neglected.
2. The art of war, then, is governed by five constant factors, to be taken into account in one's deliberations, when seeking to determine the conditions obtaining in the field. These are: The Moral Law, Heaven, Earth, The Commander, Method and discipline.
3. All warfare is based on deception. Hence, when able to attack, we must seem unable; when using our forces, we must seem inactive; when we are near, we must make the enemy believe we are far away; when far away, we must make him believe we are near.
4. If your enemy is secure at all points, be prepared for him. If he is in superior strength, evade him. If your opponent is of temper, irritate him. Pretend to be weak, that he may grow arrogant.

CHAPTER 2: WAGING WAR
1. In the operations of war, when there are in the field a thousand swift chariots, as many heavy chariots, and a hundred thousand mail-clad soldiers, with provisions enough to carry them a thousand li, the expenditure at home and at the front will reach a total of a thousand ounces of silver per day.
2. When you engage in actual fighting, if victory is long in coming, then men's weapons will grow dull and their ardor will be damped. If you lay siege to a town, you will exhaust your strength.
3. In war, then, let your great object be victory, not lengthy campaigns. Thus it may be known that the leader of armies is the arbiter of the people's fate, the man on whom it depends whether the nation shall be in peace or in peril.
            """.trimIndent()
        ),
        Book(
            id = 4,
            title = "The Great Gatsby",
            author = "F. Scott Fitzgerald",
            totalPages = 48,
            currentPage = 0,
            lastReadDate = System.currentTimeMillis() - 250000000, // 3 days ago
            estimateTimeRemainingMinutes = 150,
            coverColorHex = "#1C2A38", // Deep charcoal/midnight teal
            category = "Fiction",
            language = "English",
            isFavorite = false,
            description = "The Great Gatsby is a 1925 novel by American writer F. Scott Fitzgerald. Set in the Jazz Age on Long Island, near New York City, the novel depicts first-person narrator Nick Carraway's interactions with mysterious millionaire Jay Gatsby and Gatsby's obsession to reunite with his former lover, Daisy Buchanan.",
            content = """
CHAPTER 1: THE FRESH GREEN BREAST OF THE WORLD
1. In my younger and more vulnerable years my father gave me some advice that I've been turning over in my mind ever since.
2. "Whenever you feel like criticizing any one," he told me, "just remember that all the people in this world haven't had the advantages that you've had."
3. He didn't say any more, but we've always been unusually communicative in a reserved way, and I understood that he meant a great deal more than that. In consequence, I'm inclined to reserve all judgments, a habit that has opened up many curious natures to me and also made me the victim of not a few veteran bores.
4. Gatsby, who represented everything for which I have an unaffected scorn. If personality is an unbroken series of successful gestures, then there was something gorgeous about him, some heightened sensitivity to the promises of life.
5. And as I sat there brooding on the old, unknown world, I thought of Gatsby's wonder when he first picked out the green light at the end of Daisy's dock. He had come a long way to this blue lawn, and his dream must have seemed so close that he could hardly fail to grasp it. He did not know that it was already behind him.
6. So we beat on, boats against the current, borne back ceaselessly into the past.
            """.trimIndent()
        )
    )
}
