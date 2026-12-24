package com.example.foldableui.feature.mail

import androidx.compose.runtime.Immutable
import com.example.foldableui.day.People
import com.example.foldableui.day.Person

@Immutable
data class Letter(
    val id: String,
    val from: Person,
    val subject: String,
    val received: String,
    val body: List<String>,
    val isUnread: Boolean = false,
    val isStarred: Boolean = false,
    val reply: String? = null,
)

/** Everything in the letter box on 19 November, newest first. */
internal val letterBox: List<Letter> = listOf(
    Letter(
        id = "etsuko-today",
        from = People.Etsuko,
        subject = "This afternoon",
        received = "12:52",
        body = listOf(
            "Bring something you have folded, however crooked. The crooked ones tell me more.",
            "The door sticks in this weather, so give it a push. We start at two. There will be sweet potato cake, " +
                    "and there will be far too much of it.",
            "Etsuko",
        ),
        isUnread = true,
    ),
    Letter(
        id = "leif-tonight",
        from = People.Leif,
        subject = "Kiyomizu tonight",
        received = "11:20",
        body = listOf(
            "They light the maples at half past five.",
            "Shall we say quarter to six at the main gate? I will be the one standing on the wrong side of it.",
            "After that I am told there is aubergine. I can bring sake, or just an appetite.",
            "Leif",
        ),
        isUnread = true,
    ),
    Letter(
        id = "kenji-boiler",
        from = People.Kenji,
        subject = "The boiler, again",
        received = "9:05",
        body = listOf(
            "Good morning. The boiler made a noise at six. It was probably not you.",
            "If the water runs cold, turn the small tap behind the washing machine to the left and count to ten. " +
                    "If it runs hot, please do not turn anything.",
            "There are persimmons on the step. They are for you.",
            "Kenji",
        ),
    ),
    Letter(
        id = "halden-proofs",
        from = People.Halden,
        subject = "Proofs for spring",
        received = "Yesterday",
        body = listOf(
            "The proofs came back from the printer and they are good. The indigo is the indigo we asked for.",
            "Can we go through them on Friday at one? It is five in the morning here, so please speak slowly.",
            "The stand in Tokyo is booked: number 14, by the window.",
            "Studio Halden",
        ),
        isStarred = true,
    ),
    Letter(
        id = "mum-plants",
        from = People.Mum,
        subject = "Your plants are alive",
        received = "Tuesday",
        body = listOf(
            "The fern is fine. The other one was already like that when I arrived.",
            "Your father watched the whole film about the paper village and now wants to make some in the bath. " +
                    "Please send him a photograph of somewhere with proper equipment.",
            "Are you eating?",
            "Mum",
        ),
    ),
    Letter(
        id = "ticket-tokyo",
        from = People.TicketOffice,
        subject = "Your seat to Tokyo",
        received = "Monday",
        body = listOf(
            "Saturday 21 November, 8:24 from Kyoto. Car 7, seat 12E.",
            "On a clear morning you will see Mount Fuji on that side, about an hour and a half after leaving.",
            "Please keep this letter with you.",
        ),
    ),
    Letter(
        id = "kurotani-sheets",
        from = People.Kurotani,
        subject = "Your ten sheets",
        received = "12 Nov",
        body = listOf(
            "Your ten sheets are dry. One has a small leaf in it. We left it there because it looked happy.",
            "We will post them to the machiya, so that nobody has to fold them on the train.",
        ),
    ),
    Letter(
        id = "etsuko-book",
        from = People.Etsuko,
        subject = "About the book",
        received = "11 Nov",
        body = listOf(
            "Keep The Book of Tea for as long as you need it. The fourth chapter is about rooms like the one you " +
                    "are sleeping in.",
            "I have underlined some parts. Please disagree with them.",
            "Etsuko",
        ),
    ),
)
