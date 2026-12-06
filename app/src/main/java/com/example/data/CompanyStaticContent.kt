package com.example.data

object CompanyStaticContent {

    val services: List<CompanyService> = listOf(
        CompanyService(
            id = "svc_website_dev",
            title = "Website Development",
            summary = "Fast, mobile-responsive websites and landing pages engineered for clean performance, SEO readiness, and clear conversion paths.",
            deliverables = listOf("Mobile-First UI", "Contact & Lead Forms", "SEO Meta Setup", "Performance Optimization"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_business_web",
            title = "Business Websites",
            summary = "Multi-page company websites for startups, clinics, shops, and service firms with WhatsApp integration and clear service pages.",
            deliverables = listOf("Multi-Page Layout", "Services & Contact Pages", "WhatsApp CTA Integration", "Basic On-Page SEO"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_portfolio_web",
            title = "Portfolio Websites",
            summary = "Personal brand, creator, consultant, and studio showcase websites tailored to present work cleanly across phones and desktops.",
            deliverables = listOf("Custom Showcase Grid", "About & Resume Section", "Enquiry Form", "Social Links Integration"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_ecommerce",
            title = "E-commerce",
            summary = "Online stores with product catalogues, cart flows, order management, and third-party payment gateway integration.",
            deliverables = listOf("Product Catalogue", "Cart & Checkout Flow", "Admin Order Panel", "Payment Gateway Setup"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_custom_webapp",
            title = "Custom Web Applications",
            summary = "Bespoke web dashboards, portals, booking systems, and SaaS MVPs built with authentication and cloud database architecture.",
            deliverables = listOf("Role-Based Auth", "Cloud Database Layer", "Admin & Client Dashboards", "API Integrations"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_ai_chatbots",
            title = "AI Chatbots",
            summary = "Smart website sales and customer support assistants grounded in your real business catalogue, FAQs, and lead capture workflow.",
            deliverables = listOf("Custom Knowledge Grounding", "Lead & Quote Capture", "Website Widget Embed", "Prompt Guardrails"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_ai_automation",
            title = "AI Integration and Automation",
            summary = "Practical AI workflow automation connecting forms, CRM enquiries, document summaries, and smart responses to your existing tools.",
            deliverables = listOf("Workflow Mapping", "LLM API Integration", "Automated Triage", "Error & Rate Handling"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Quote"
        ),
        CompanyService(
            id = "svc_maintenance",
            title = "Website Maintenance",
            summary = "Ongoing technical updates, bug fixes, security patching, backup verification, and content tweaks billed transparently as needed.",
            deliverables = listOf("Security Patching", "Uptime & Bug Fixes", "Content Updates", "Performance Checks"),
            startingPriceInr = 0L,
            billingLabel = "Custom INR Retainer"
        )
    )

    val extraCostDisclosures: List<String> = listOf(
        "Domain name registration & annual renewal (billed at registrar actuals)",
        "Web/cloud hosting, database scaling, and SSL infrastructure costs",
        "Ongoing post-launch website maintenance & feature change requests",
        "AI / LLM API token usage and cloud AI quota charges at provider rates",
        "Third-party services (payment gateways, WhatsApp Business API, SMS/email providers)"
    )

    val securityPillars: List<SecurityPillar> = listOf(
        SecurityPillar(
            title = "Transparent Scope & Upfront INR Pricing",
            detail = "Every project starts with a clear written requirement review and confirmed INR quotation before work begins — no hidden fees."
        ),
        SecurityPillar(
            title = "Zero-Trust Cloud Security",
            detail = "Built with Google Sign-In, role-based access control, and strict Firestore rules protecting every client quotation, enquiry, and invoice."
        ),
        SecurityPillar(
            title = "No Public Admin Registration",
            detail = "Administrative roles cannot be self-assigned. Only verified ANRIVONTECHX admins can edit live pricing or approve quotations."
        ),
        SecurityPillar(
            title = "Honest Startup Accountability",
            detail = "As a newly established technology startup, we earn trust through clear communication, real deliverables, and zero inflated claims."
        )
    )

    // Official Startup Brand Identity & Founder Details (Strictly authentic — zero fabricated awards/clients/team)
    const val COMPANY_NAME = "ANRIVONTECHX"
    const val COMPANY_DISPLAY_NAME = "AnrivonTechX"
    const val COMPANY_TAGLINE = "Innovate • Build • Grow"
    const val OFFICIAL_EMAIL = "anrivontechx@gmail.com"
    const val OFFICIAL_EMAIL_MAILTO = "mailto:anrivontechx@gmail.com"
    const val OFFICIAL_WEBSITE = "https://anrivontechx.com"
    const val FOUNDER_NAME = "Ankit Gupta"
    const val FOUNDER_INITIALS = "AG"
    const val FOUNDER_DESIGNATION = "Founder"

    fun buildMailtoUrl(email: String = OFFICIAL_EMAIL, subject: String? = null): String {
        val cleanEmail = email.trim().ifBlank { OFFICIAL_EMAIL }
        val cleanSubject = subject?.trim().orEmpty()
        return if (cleanSubject.isBlank()) {
            "mailto:$cleanEmail"
        } else {
            val encoded = java.net.URLEncoder.encode(cleanSubject, "UTF-8").replace("+", "%20")
            "mailto:$cleanEmail?subject=$encoded"
        }
    }

    const val ABOUT_COMPANY_SUMMARY =
        "We are an innovative technology startup dedicated to transforming ideas into powerful digital experiences. " +
            "We help businesses and individuals grow through modern website development, AI-powered solutions, " +
            "intelligent automation and creative digital technologies. Our focus is on building reliable, scalable " +
            "and affordable solutions that make technology simpler and more accessible."

    const val COMPANY_VISION =
        "To build a future where technology empowers every business to innovate, grow and succeed."

    const val COMPANY_MISSION =
        "To deliver smart, creative and impactful digital solutions that solve real-world problems."

    data class CoreValueItem(
        val id: String,
        val title: String,
        val description: String
    )

    val coreValues: List<CoreValueItem> = listOf(
        CoreValueItem(
            id = "val_innovation",
            title = "Innovation",
            description = "Transforming fresh ideas into modern websites, AI-powered workflows, and creative digital solutions."
        ),
        CoreValueItem(
            id = "val_quality",
            title = "Quality",
            description = "Crafting clean, responsive, and thoughtfully engineered digital products built to last."
        ),
        CoreValueItem(
            id = "val_transparency",
            title = "Transparency",
            description = "Upfront INR starting guidance, written scope clarity, and open disclosure of all project costs."
        ),
        CoreValueItem(
            id = "val_customer_satisfaction",
            title = "Customer Satisfaction",
            description = "Listening closely to every business goal and tailoring solutions around real-world outcomes."
        ),
        CoreValueItem(
            id = "val_reliability",
            title = "Reliability",
            description = "Delivering scalable, dependable technology that businesses and individuals can trust every day."
        )
    )

    data class ResponsibilityGroup(
        val title: String,
        val items: List<String>
    )

    data class TeamMemberProfile(
        val id: String,
        val fullName: String,
        val initials: String,
        val designation: String,
        val department: String,
        val company: String,
        val focusTags: List<String>,
        val responsibilities: List<String>,
        val responsibilityGroups: List<ResponsibilityGroup> = emptyList()
    )

    /**
     * Official current pre-launch team members at AnrivonTechX (strictly authentic — zero invented
     * photos, qualifications, certifications, experience, or social links).
     */
    val teamMembers: List<TeamMemberProfile> = listOf(
        TeamMemberProfile(
            id = "rudra_roy",
            fullName = "Rudra Roy",
            initials = "RR",
            designation = "Chief Technology Officer (CTO) & Cyber Security Specialist",
            department = "Technology & Cyber Security",
            company = COMPANY_DISPLAY_NAME,
            focusTags = listOf("Technology Strategy", "Technical Architecture", "Cyber Security", "Secure Coding"),
            responsibilities = listOf(
                "Lead the company's technology strategy.",
                "Oversee software and application development.",
                "Guide technical architecture and infrastructure.",
                "Coordinate the technology development team.",
                "Explore emerging technologies and innovations.",
                "Identify potential security vulnerabilities.",
                "Help protect company applications and data.",
                "Perform authorized security testing.",
                "Recommend security improvements.",
                "Promote secure coding practices."
            ),
            responsibilityGroups = listOf(
                ResponsibilityGroup(
                    title = "As CTO",
                    items = listOf(
                        "Lead the company's technology strategy.",
                        "Oversee software and application development.",
                        "Guide technical architecture and infrastructure.",
                        "Coordinate the technology development team.",
                        "Explore emerging technologies and innovations."
                    )
                ),
                ResponsibilityGroup(
                    title = "As Cyber Security Specialist",
                    items = listOf(
                        "Identify potential security vulnerabilities.",
                        "Help protect company applications and data.",
                        "Perform authorized security testing.",
                        "Recommend security improvements.",
                        "Promote secure coding practices."
                    )
                )
            )
        ),
        TeamMemberProfile(
            id = "arvind_kumar_verma",
            fullName = "Arvind Kumar Verma",
            initials = "AV",
            designation = "Frontend Developer",
            department = "Technology & Development",
            company = COMPANY_DISPLAY_NAME,
            focusTags = listOf("HTML", "CSS", "JavaScript", "Responsive UI/UX"),
            responsibilities = listOf(
                "Developing responsive and user-friendly interfaces.",
                "Building and maintaining frontend components.",
                "Working with HTML, CSS, JavaScript and modern frontend technologies.",
                "Improving website and application UI/UX.",
                "Collaborating with backend developers.",
                "Fixing frontend bugs and optimizing performance."
            )
        ),
        TeamMemberProfile(
            id = "akhilesh_goswami",
            fullName = "Akhilesh Goswami",
            initials = "AG",
            designation = "Software Developer",
            department = "Software Development",
            company = COMPANY_DISPLAY_NAME,
            focusTags = listOf("Software Development", "Clean Code", "Feature Engineering", "Testing & Performance"),
            responsibilities = listOf(
                "Software and application development.",
                "Writing clean and efficient code.",
                "Developing new features.",
                "Debugging and fixing software issues.",
                "Testing and improving application performance.",
                "Collaborating with other developers.",
                "Contributing to innovative technology solutions."
            )
        ),
        TeamMemberProfile(
            id = "rishav_raj",
            fullName = "Rishav Raj",
            initials = "RR",
            designation = "Business Development Associate",
            department = "Business & Operations",
            company = COMPANY_DISPLAY_NAME,
            focusTags = emptyList(),
            responsibilities = emptyList()
        ),
        TeamMemberProfile(
            id = "niraj_gupta",
            fullName = "Niraj Gupta",
            initials = "NG",
            designation = "Healthcare Business Development Associate",
            department = "Healthcare Business Development",
            company = COMPANY_DISPLAY_NAME,
            focusTags = listOf(
                "Healthcare Research",
                "Client Relationships",
                "Healthcare Digital Solutions",
                "Business Development"
            ),
            responsibilities = listOf(
                "Healthcare and pharmaceutical industry research.",
                "Finding potential healthcare clients.",
                "Building business relationships with healthcare organizations.",
                "Identifying healthcare software and digital solution opportunities.",
                "Supporting healthcare business development and client communication."
            )
        )
    )
}

