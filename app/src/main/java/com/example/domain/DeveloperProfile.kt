package com.example.domain

/**
 * Single configuration source for the Developer Profile / About / Contact / Support section.
 * Update details here in one place.
 */
data class DeveloperProject(
    val name: String,
    val description: String,
    val status: String
)

data class MissionItem(
    val id: String,
    val text: String
)

enum class SupportRequestType(
    val title: String,
    val subtitle: String,
    val emailSubject: String
) {
    PROBLEM_REPORT(
        title = "Report a Problem",
        subtitle = "Tell us what went wrong",
        emailSubject = "[VALTE] Problem report"
    ),
    TECHNICAL_SUPPORT(
        title = "Request Technical Support",
        subtitle = "Get help from the developer",
        emailSubject = "[VALTE] Support request"
    ),
    FEEDBACK(
        title = "Send Feedback",
        subtitle = "Share ideas to improve VALTE",
        emailSubject = "[VALTE] Feedback"
    )
}

object DeveloperProfile {
    const val NAME = "Ambisa Girma"
    const val INITIALS = "AG"
    const val TITLE = "Full-Stack Developer"
    const val LABEL = "VALTE Developer"
    const val PRODUCT = "VALTE Cash Management App"
    const val PHONE = "+251919110619"
    const val EMAIL = "ambogirma89@gmail.com"
    const val PHOTO_ALT = "Ambisa Girma, Full-Stack Developer"

    const val ABOUT_PARAGRAPH_1 =
        "I am Ambisa Girma, a passionate Ethiopian Full-Stack Developer interested in software engineering, digital innovation and building useful technology solutions."
    const val ABOUT_PARAGRAPH_2 =
        "I enjoy creating modern, reliable and user-friendly applications that solve real-world problems."

    const val VISION_HEADING = "My Vision \u2013 2030"
    const val VISION_STATEMENT =
        "To become one of Ethiopia's leading software developers by 2030, building innovative technology solutions that contribute to Ethiopia's digital transformation and inspire the next generation of developers."
    const val VISION_MOTTO = "DREAM BIG.\nBUILD SMART.\nINSPIRE OTHERS."

    val MISSIONS: List<MissionItem> = listOf(
        MissionItem("reliable", "Build reliable digital products"),
        MissionItem("solve", "Solve real-world problems through technology"),
        MissionItem("improve", "Continuously improve my programming skills"),
        MissionItem("ecosystem", "Contribute to Ethiopia's technology ecosystem"),
        MissionItem("inspire", "Inspire young Ethiopian developers")
    )

    val SKILLS: List<String> = listOf(
        "Full-Stack Development",
        "Software Engineering",
        "Digital Innovation"
    )

    val PROJECTS: List<DeveloperProject> = listOf(
        DeveloperProject(
            name = "VALTE",
            description = "Cash Management App",
            status = "Current"
        )
    )

    val FULL_CONTACT_TEXT: String =
        "$NAME - $TITLE\nPhone: $PHONE\nEmail: $EMAIL"
}
