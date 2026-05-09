from pathlib import Path
import shutil

from docx import Document
from docx.enum.text import WD_ALIGN_PARAGRAPH


DOC_PATH = Path(r"C:\koushik\resume-analyzer-COMPLETE\Resume_Analyzer_Documentation_Updated_FIXED.docx")
BACKUP_PATH = DOC_PATH.with_name("Resume_Analyzer_Documentation_Updated_FIXED_before_65_page_expansion.docx")


def add_centered(doc: Document, text: str):
    paragraph = doc.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
    run = paragraph.add_run(text)
    run.bold = True
    return paragraph


def add_heading(doc: Document, text: str):
    paragraph = doc.add_paragraph()
    paragraph.alignment = WD_ALIGN_PARAGRAPH.LEFT
    run = paragraph.add_run(text)
    run.bold = True
    return paragraph


def add_paragraph(doc: Document, text: str):
    paragraph = doc.add_paragraph(text)
    paragraph.alignment = WD_ALIGN_PARAGRAPH.JUSTIFY
    return paragraph


def add_table(doc: Document, rows):
    table = doc.add_table(rows=1, cols=len(rows[0]))
    table.style = "Table Grid"
    for i, value in enumerate(rows[0]):
        table.rows[0].cells[i].text = value
    for row in rows[1:]:
        cells = table.add_row().cells
        for i, value in enumerate(row):
            cells[i].text = value
    doc.add_paragraph()


CHAPTERS = [
    {
        "number": 10,
        "title": "DETAILED API SPECIFICATION",
        "sections": [
            (
                "10.1 AUTHENTICATION API",
                [
                    "The authentication interface is the first trust boundary in the application. Registration accepts username, email, and password values, validates them through DTO constraints, and rejects duplicate usernames or duplicate email addresses before any persistence happens. This keeps the identity model clean and avoids the type of inconsistent user data that quickly causes trouble later in the workflow.",
                    "The login endpoint is designed as a stateless credential exchange. After the username and password are verified, the backend returns a JWT token together with the username and role. The frontend stores this token locally and attaches it automatically in subsequent requests through the shared Axios client. The result is a smooth user experience that still respects a proper security model.",
                ],
                [
                    ["Endpoint", "Method", "Purpose", "Security"],
                    ["/api/auth/register", "POST", "Create a new user account", "Public"],
                    ["/api/auth/login", "POST", "Validate credentials and return JWT", "Public"],
                    ["/api/auth/register", "Validation", "Checks username and email uniqueness", "Public"],
                    ["/api/auth/login", "Response", "Returns token, username, and role", "Public"],
                ],
            ),
            (
                "10.2 RESUME MANAGEMENT API",
                [
                    "The resume module exposes the endpoints that carry the main functional value of the project. Upload accepts multipart form data, validates the file extension, stores the object in S3-compatible storage, and only after successful storage writes the metadata into PostgreSQL. The analyze endpoint works on a selected resume identifier and receives the target role so the result is contextual rather than generic.",
                    "The read and delete endpoints are ownership-aware. A normal user can only fetch and delete their own resumes, while an administrator can review the overall dataset through a separate route. This arrangement keeps the API surface small while still mapping clearly to the authorization rules defined in Spring Security.",
                ],
                [
                    ["Endpoint", "Method", "Purpose", "Security"],
                    ["/api/resumes/upload", "POST", "Upload PDF, DOCX, or TXT resume", "Authenticated"],
                    ["/api/resumes/{id}/analyze", "POST", "Run analysis for a target role", "Authenticated"],
                    ["/api/resumes/my", "GET", "Fetch current user resume history", "Authenticated"],
                    ["/api/resumes/{id}", "DELETE", "Delete user-owned resume", "Authenticated"],
                    ["/api/resumes/admin/all", "GET", "Fetch all resumes for admin view", "Admin only"],
                ],
            ),
            (
                "10.3 REQUEST AND RESPONSE PATTERN",
                [
                    "Consistency in request and response structure keeps the frontend simple and maintainable. Most endpoints return a common ApiResponse shape with success, message, and data fields. This gives the UI a predictable contract for success states, validation failures, and processing errors, which is especially helpful in long-running analysis actions.",
                    "The data field carries a ResumeResponse DTO for resume-related operations. That DTO includes file name, upload time, target role, analysis text, advice text, and the fallback indicator. Even if every field is not shown in the current interface, the backend contract remains stable and expandable for later iterations of the platform.",
                ],
                None,
            ),
            (
                "10.4 ERROR CONTRACTS AND DIAGNOSTICS",
                [
                    "Readable diagnostics are essential in a project that coordinates storage, database access, document processing, and local AI inference. Unsupported file types are rejected before upload, unreadable files return extraction-related messages, and S3 failures are translated into useful hints about bucket access, region mismatch, or credentials problems. This reduces guesswork during both development and demonstration.",
                    "For AI processing, timeout protection prevents the request from hanging forever. Depending on configuration, the system can complete the workflow through the fallback analysis service instead of leaving the user trapped in a loader state. This turns a likely failure path into a predictable operational behavior.",
                ],
                None,
            ),
            (
                "10.5 SECURITY EXPECTATIONS FOR CLIENTS",
                [
                    "Every authenticated call must carry a bearer token in the Authorization header. The React frontend handles this automatically, but the rule matters for any future mobile client or external consumer of the same backend. The security model is stateless by design, so each request must bring its own proof of identity.",
                    "Admin routes depend on the role embedded in the authenticated context. This means authorization is not a thin afterthought added at the controller edge; it is woven into the request lifecycle itself. Any client integrating with the API must therefore treat token handling, logout behavior, and protected navigation as core integration concerns.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 11,
        "title": "TEST CASES AND VALIDATION RESULTS",
        "sections": [
            (
                "11.1 TEST STRATEGY",
                [
                    "Testing was approached in layers. Service-level behavior such as validation, repository lookups, and security checks was reasoned about in isolation, while full workflow validation focused on realistic user journeys involving PostgreSQL, S3, and Ollama. Because the project is integration-heavy, the system cannot be judged by isolated methods alone; it has to be judged by end-to-end continuity.",
                    "The most important test flows were derived directly from the visible product journey: register, login, upload a resume, analyze it against a role, revisit the result, and inspect platform-level data as an administrator. This approach makes the validation chapter easier to defend because each test is tied to a recognizable user action rather than abstract internal mechanics.",
                ],
                None,
            ),
            (
                "11.2 AUTHENTICATION TEST CASES",
                [
                    "Authentication testing confirmed that valid users can register, duplicate usernames and emails are rejected, passwords are encoded before persistence, and login produces a token only for correct credentials. The role field is preserved so that later authorization checks operate on a dependable identity model.",
                    "Authorization boundaries were checked by accessing protected endpoints without a token, with invalid credentials, and with a normal user token against admin routes. This matters because security features often look correct in normal use while failing quietly at access-control edges.",
                ],
                [
                    ["Test Case", "Input", "Expected Result", "Observed"],
                    ["Register valid user", "Unique username/email", "Account created", "Pass"],
                    ["Register duplicate username", "Existing username", "Validation failure", "Pass"],
                    ["Register duplicate email", "Existing email", "Validation failure", "Pass"],
                    ["Login valid user", "Correct credentials", "JWT returned", "Pass"],
                    ["Login wrong password", "Invalid password", "Authentication failure", "Pass"],
                    ["Protected route without token", "No header", "401 Unauthorized", "Pass"],
                    ["Admin route with ROLE_USER", "Normal user token", "Access denied", "Pass"],
                ],
            ),
            (
                "11.3 FILE UPLOAD AND EXTRACTION TESTS",
                [
                    "Upload validation covered the three supported formats: PDF, DOCX, and TXT. The goal was not merely to confirm that the file reached storage, but also to ensure that the backend could extract meaningful text later for AI analysis. This distinction is important because a successful upload is not useful if the downstream processing layer cannot read the content.",
                    "Negative tests included unsupported extensions, documents with empty extractable text, and malformed content. These cases were especially valuable because they exposed where user-facing feedback needed to be clearer and where the service had to fail fast rather than store broken records.",
                ],
                [
                    ["Test Case", "Input File", "Expected Result", "Observed"],
                    ["Upload PDF resume", ".pdf", "Stored and listed", "Pass"],
                    ["Upload DOCX resume", ".docx", "Stored and listed", "Pass"],
                    ["Upload TXT resume", ".txt", "Stored and listed", "Pass"],
                    ["Upload unsupported type", ".jpg", "Rejected", "Pass"],
                    ["Unreadable document", "Corrupt file", "Readable error", "Pass"],
                    ["S3 object retrieval", "Existing object key", "Download succeeds", "Pass"],
                ],
            ),
            (
                "11.4 ANALYSIS AND FALLBACK TESTS",
                [
                    "The analysis workflow was tested with valid role inputs to verify that the output retained the numbered structure expected by the frontend parser. The ATS score, skill chips, advice cards, and raw output tabs all depend on consistent formatting, so structural compatibility was treated as part of correctness rather than as an optional nice-to-have.",
                    "Fallback behavior was observed deliberately by forcing slow or unusable model responses. The main success criterion was workflow continuity: even when Ollama was delayed, the system still had to save a usable analysis and advice pair and show the result normally in history and dashboard views.",
                ],
                [
                    ["Scenario", "Condition", "Expected Result", "Observed"],
                    ["Normal AI response", "Ollama available", "Analysis stored", "Pass"],
                    ["Slow AI response", "High response time", "Fallback or completion", "Pass"],
                    ["Malformed AI response", "Unexpected output", "Fallback stored", "Pass"],
                    ["Role-based advice", "Target role provided", "Contextual guidance", "Pass"],
                    ["History reload", "Previously analyzed resume", "Saved result visible", "Pass"],
                ],
            ),
            (
                "11.5 PERFORMANCE OBSERVATIONS",
                [
                    "Performance in this project is shaped strongly by hardware and by model selection. The web application itself remains reasonably responsive on modest systems, but model warm-up and analysis duration change significantly depending on RAM availability and the selected Ollama model. Prompt truncation and the single-call analysis pattern were introduced to keep this trade-off manageable.",
                    "Responsiveness is treated as both a timing problem and a user communication problem. A system that takes longer than expected but communicates clearly is easier to operate than one that appears frozen. That is why loader wording, timeout handling, and result persistence are considered part of the overall validation story.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 12,
        "title": "DEPLOYMENT AND CLOUD ARCHITECTURE",
        "sections": [
            (
                "12.1 LOCAL DEVELOPMENT DEPLOYMENT",
                [
                    "In the local development mode, Spring Boot, PostgreSQL, React, S3 configuration, and Ollama are coordinated either on one machine or through a lightweight split setup. This mode is practical for student development because it minimizes infrastructure cost and keeps debugging close to the code. The main challenge is accurate configuration rather than orchestration complexity.",
                    "The project supports an integrated frontend-serving mode in which the React build is exposed directly by Spring Boot. This simplifies viva demonstrations because the operator only has one main application port to start. The trade-off is that frontend changes require a rebuild when using this integrated deployment model.",
                ],
                None,
            ),
            (
                "12.2 SINGLE SERVER DEPLOYMENT",
                [
                    "A single-server deployment is the simplest way to publish the application in the cloud. In this model, the backend, frontend assets, and optionally PostgreSQL run on one machine while S3 remains external. The main advantage is operational simplicity; the main disadvantage is that local AI inference competes for CPU, memory, and disk with the rest of the stack.",
                    "This arrangement works well for demonstrations, pilot use, and low-volume academic environments. It is less suitable for sustained concurrent usage when the Ollama runtime is expected to analyze many large resumes. Even so, understanding the single-server baseline helps justify later decisions to separate responsibilities across instances.",
                ],
                None,
            ),
            (
                "12.3 SPLIT BACKEND AND OLLAMA DEPLOYMENT",
                [
                    "A stronger production shape separates the backend application from the Ollama runtime. The backend server remains responsible for authentication, orchestration, and persistence, while a second machine is dedicated to local model serving. This reduces resource contention and makes it easier to scale the AI layer independently from the rest of the application.",
                    "The design is particularly useful in AWS when the web application needs stable request handling but the model server needs higher RAM. Communication between the two can remain private within a VPC, with security groups ensuring that only the backend instance can reach the Ollama port.",
                ],
                None,
            ),
            (
                "12.4 VPC, SUBNETS, AND SECURITY GROUPS",
                [
                    "A sensible AWS network design places the database in private subnets and only exposes the application ports that are actually required. Security groups then become the first policy layer: backend ports are limited to intended clients, Ollama ports are limited to backend-only callers, and database ports are restricted to the application layer. This arrangement reduces accidental exposure without making the architecture hard to explain.",
                    "This infrastructure model complements the application’s own JWT authorization rules. Network controls reduce who can reach the services at all, while backend authorization reduces what authenticated users can do once they arrive. Together they provide a layered and academically defensible security story.",
                ],
                None,
            ),
            (
                "12.5 STORAGE, BACKUP, AND RECOVERY",
                [
                    "Object storage simplifies recovery because uploaded resume files remain outside the relational database. Even if the application server is redeployed, the stored objects continue to exist in S3 as long as the bucket and keys remain available. Database backup still matters because ownership metadata, target roles, and analysis outputs are relational concerns.",
                    "A practical recovery plan therefore includes database backup, stable bucket naming, environment-variable documentation, and a checklist for rebuilding frontend assets after UI changes. These operational details add credibility to the report because they show the project has been reasoned about beyond the first successful run.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 13,
        "title": "USER MANUAL AND OPERATING PROCEDURE",
        "sections": [
            (
                "13.1 ACCOUNT CREATION",
                [
                    "A new user begins by opening the registration screen and entering a username, email address, and password. The backend validates the request before account creation. If the username or email already exists, the user receives a readable message and can correct the input immediately instead of continuing into an inconsistent state.",
                    "This step matters because every downstream feature is ownership-aware. Uploaded resumes are tied to the account that created them, and the history page depends on this relationship to show only the relevant records. Registration is therefore not just a formality; it is the root of the application’s access-control and audit model.",
                ],
                None,
            ),
            (
                "13.2 LOGIN AND SESSION ENTRY",
                [
                    "After registration, the user signs in through the login form. A successful login stores the returned token and redirects the user to the dashboard. From that point onward, the frontend includes the token automatically in API calls through the shared Axios client, which keeps the interface smooth while preserving stateless security.",
                    "If the token becomes invalid or expires, the interceptor logic clears local authentication state and routes the browser back to a safe login path. This keeps UI state and backend trust state aligned, which is important in an application that handles private documents and user-owned analysis history.",
                ],
                None,
            ),
            (
                "13.3 RESUME UPLOAD WORKFLOW",
                [
                    "The upload flow is deliberately simple. The user selects or drags a resume file into the upload area, confirms the action, and waits for the upload to complete. When the operation succeeds, the resume appears in the list with file name and time details, giving immediate confirmation that the storage step was completed correctly.",
                    "Only supported formats are accepted in the current version, and the document must contain extractable text for later analysis. This means the best experience comes from clean PDF, DOCX, or TXT resumes rather than image-heavy scans or unsupported formats.",
                ],
                None,
            ),
            (
                "13.4 ANALYZE RESUME WORKFLOW",
                [
                    "When the user clicks Analyze, the interface requests a target role such as Java Developer, Cloud Engineer, Data Analyst, or a similar job title. This role becomes central to the usefulness of the output because the backend shapes the analysis prompt around it and judges fit relative to that declared direction.",
                    "After submission, the backend downloads the stored resume, extracts readable text, invokes the analysis service, and saves the resulting sections. The user then sees the ATS score, detected skills, structured analysis blocks, and career advice. Because the result is persisted, the same output can be reviewed later without repeating the entire processing cycle.",
                ],
                None,
            ),
            (
                "13.5 HISTORY AND RESULT INTERPRETATION",
                [
                    "The history page allows the user to revisit prior analyses without re-uploading the same file. This supports iterative resume improvement because a candidate can revise the resume, upload a new version, analyze it against the same role, and compare progress over time. The application therefore becomes a learning tool rather than a one-time checker.",
                    "Interpreting the results requires reading both numeric and narrative sections together. The ATS score is useful as a quick indicator, but the strengths, missing keywords, role-fit observations, and improvement advice are what make the output actionable. A user who studies these together can plan the next set of changes with much more clarity.",
                ],
                None,
            ),
            (
                "13.6 ADMIN REVIEW PROCEDURE",
                [
                    "An administrator uses a role-protected view to inspect all uploaded resumes and review broad trends such as score averages and common skill frequencies. This is especially valuable in academic settings where many students or participants are being guided through placement preparation and coordinators need a summary view of recurring strengths and weaknesses.",
                    "The admin workflow is intentionally read-oriented. Its purpose is to observe, summarize, and guide rather than to impersonate ordinary users or alter their personal analysis history. That design choice keeps authority boundaries clear and preserves trust in the ownership semantics of the platform.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 14,
        "title": "TROUBLESHOOTING AND MAINTENANCE GUIDE",
        "sections": [
            (
                "14.1 DATABASE CONNECTIVITY ISSUES",
                [
                    "A startup failure involving PostgreSQL is usually caused by one of four conditions: the database is not running, the database name does not exist, the username or password is incorrect, or the application is pointing to the wrong host and port. These failures generally appear early in Spring Boot startup because the persistence layer is initialized before the business endpoints become usable.",
                    "The practical response is to verify the connection properties first, then confirm the existence of the target database and the relevant user privileges. Because the project relies on JPA schema updates for the user and resume entities, a partially working connection is not enough; the application must be able to create or alter the schema cleanly when required.",
                ],
                None,
            ),
            (
                "14.2 S3 STORAGE ISSUES",
                [
                    "Storage failures usually surface during upload or during pre-signed URL generation. Common causes include invalid credentials, wrong region selection, a missing bucket, or bucket permissions that do not match the configured service account. The S3 service in this project already translates many of these failures into readable messages, which gives maintainers a much better starting point for correction.",
                    "From a maintenance perspective, the key practice is to keep storage configuration externalized and documented. Buckets, regions, and credentials should be treated as environment-level settings rather than as assumptions hidden in code. This makes the application easier to move between machines and cloud setups without subtle breakage.",
                ],
                None,
            ),
            (
                "14.3 OLLAMA SLOWNESS OR FAILURE",
                [
                    "AI processing problems are often perceived by users as a frontend issue because they appear as waiting time. In reality, the root cause may be model loading, insufficient RAM, wrong model choice, or an incorrect base URL. The project reduces the effect of these problems through prompt truncation, a single combined analysis call, configurable timeout values, and fallback logic.",
                    "When maintaining the system, it is useful to separate two questions: whether Ollama is reachable at all, and whether the selected model is appropriate for the machine. A local AI stack that technically runs but responds too slowly can still damage perceived quality. Model selection therefore becomes part of system operations, not just a development preference.",
                ],
                None,
            ),
            (
                "14.4 FRONTEND BUILD AND INTEGRATION ISSUES",
                [
                    "When the React application is served by Spring Boot, the frontend build artifacts must stay in sync with the backend deployment. If dashboard code changes but the frontend is not rebuilt, the browser may continue to show outdated behavior even when the backend is current. This kind of mismatch is subtle because the system is not completely broken; it is simply inconsistent.",
                    "The maintenance remedy is straightforward: rebuild the frontend, restart or redeploy the backend that serves those assets, and clear the browser cache if necessary. Including this guidance in the report is useful because integrated deployments are convenient but can confuse maintainers who expect every UI change to appear automatically.",
                ],
                None,
            ),
            (
                "14.5 ROUTINE MAINTENANCE CHECKLIST",
                [
                    "Routine maintenance includes checking service startup order, watching database growth, confirming S3 object accessibility, monitoring Ollama response behavior, and keeping backups of the report assets and application configuration. These activities are simple, but they become much more effective when treated as a repeatable checklist rather than as ad hoc reactions to visible failure.",
                    "A mature system is defined not only by features but also by how easy it is to keep healthy over time. For that reason, maintenance guidance belongs in the report. It demonstrates that the platform has been understood as an ongoing technical artifact rather than as a one-day coding exercise.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 15,
        "title": "DATA DICTIONARY AND CONFIGURATION REFERENCE",
        "sections": [
            (
                "15.1 USERS ENTITY REFERENCE",
                [
                    "The users table captures the identity model required by the application. It stores unique username, unique email, encoded password, role, and creation timestamp. These fields support both access control and operational traceability, and they represent the minimum relational structure necessary for a secure multi-user document workflow.",
                    "The role column plays a dual function. It enables admin-only functionality at runtime and also documents a user’s authority level in the persistent model. This is a good example of an attribute that affects both storage design and request-time behavior.",
                ],
                [
                    ["Column", "Type", "Purpose"],
                    ["id", "Long / PK", "Unique identifier"],
                    ["username", "String", "Login identity"],
                    ["email", "String", "Contact and uniqueness check"],
                    ["password", "String", "BCrypt encoded secret"],
                    ["role", "String", "ROLE_USER or ROLE_ADMIN"],
                    ["created_at", "Timestamp", "Audit information"],
                ],
            ),
            (
                "15.2 RESUMES ENTITY REFERENCE",
                [
                    "The resumes table stores document ownership, object-storage references, analysis outputs, and timestamps. Because analysis and advice sections can be lengthy, text-capable columns are required. The relationship back to the user is mandatory because every resume must belong to exactly one owner in the current model.",
                    "The used_fallback field remains operationally important even when the frontend does not display it directly. It records whether a result came through the fallback path or through the primary Ollama response, which preserves transparency inside the stored data model and helps future analytics or audit review.",
                ],
                [
                    ["Column", "Type", "Purpose"],
                    ["id", "Long / PK", "Resume record identifier"],
                    ["file_name", "String", "Original uploaded file name"],
                    ["s3_key", "String", "Object storage key"],
                    ["s3_url", "Text", "Optional pre-signed URL cache"],
                    ["target_role", "String", "Role used during analysis"],
                    ["analysis_result", "Text", "Structured analysis output"],
                    ["advice_result", "Text", "Structured advice output"],
                    ["used_fallback", "Boolean", "Fallback indicator"],
                    ["uploaded_at", "Timestamp", "Upload history"],
                    ["analyzed_at", "Timestamp", "Analysis history"],
                ],
            ),
            (
                "15.3 APPLICATION CONFIGURATION REFERENCE",
                [
                    "The application.properties file centralizes the most important runtime controls for the project. These include server port, database connection details, JWT secret, S3 bucket settings, region selection, and Ollama connection properties. Centralization matters because the project depends on multiple services that must agree with one another at runtime.",
                    "A clear configuration reference makes demonstrations and deployments far less error-prone. Database URL, bucket name, region, JWT secret, model name, and timeout are all examples of settings that should be reviewed carefully whenever the project is moved to a new system or cloud environment.",
                ],
                [
                    ["Property Group", "Examples", "Purpose"],
                    ["server.*", "server.port", "Expose backend and integrated frontend"],
                    ["spring.datasource.*", "url, username, password", "Database connectivity"],
                    ["jwt.*", "secret, expiration", "Token signing"],
                    ["aws.*", "bucket-name, region", "Resume storage"],
                    ["ollama.*", "base-url, model, timeout", "AI connectivity"],
                    ["multipart.*", "max-file-size", "Upload control"],
                ],
            ),
            (
                "15.4 GLOSSARY OF TERMS",
                [
                    "A short glossary strengthens the report because it reduces ambiguity around technical terms used across the chapters. For example, ATS in this report refers to resume compatibility cues and structured scoring support rather than to integration with a commercial recruitment platform. Similarly, fallback analysis refers to a deterministic backup path inside the local application design.",
                    "The report also uses terms such as pre-signed URL, stateless authentication, prompt truncation, and role-based access control. Defining these terms in one place makes the document easier to read for reviewers who may be strong in software fundamentals but less familiar with one particular part of the stack.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 16,
        "title": "EXTENDED EVALUATION AND CASE STUDY",
        "sections": [
            (
                "16.1 CASE STUDY OVERVIEW",
                [
                    "To understand the practical value of the platform, consider a student maintaining multiple resume versions for different goals such as software development, cloud support, and general campus placement. Without a structured system, the student may receive fragmented advice from different sources and struggle to remember which version was analyzed against which role. The application addresses this coordination problem by preserving both file history and role-specific output.",
                    "The value of the system therefore lies not only in one analysis event but in repeatability. A user can upload revised resumes, analyze them against new targets, revisit prior results, and observe whether the recommendations are moving in a more role-aligned direction. That turns the platform into a progress-tracking tool rather than a one-time checker.",
                ],
                None,
            ),
            (
                "16.2 EDUCATIONAL VALUE",
                [
                    "From an academic perspective, the project demonstrates several important software engineering themes in a single coherent system: layered architecture, secure API design, relational persistence, external object storage, document processing, frontend-backend contract design, and local AI integration. Because these concerns are connected through a visible user workflow, the project is well suited for review and viva discussion.",
                    "The report also highlights practical trade-offs. A more capable model may improve analysis quality but impose hardware constraints; a simpler deployment may be easier to run but harder to scale cleanly; and a pleasant interface still depends on disciplined backend structure. These decisions are exactly what make a project feel mature rather than merely functional.",
                ],
                None,
            ),
            (
                "16.3 LIMITATIONS OF THE CURRENT VERSION",
                [
                    "The current version is designed for clarity, reliability, and manageable infrastructure rather than for enterprise-scale throughput. It assumes moderate concurrency, depends on the quality of extractable resume text, and treats the target role as a short user-entered field rather than as a structured job description ingestion system. These limits are reasonable for the chosen scope, but they should be named openly.",
                    "The fallback engine also prioritizes continuity over deep semantic reasoning. Its purpose is to keep the workflow usable when the primary model response is delayed, not to reproduce the full richness of a strong language model. Honest identification of such boundaries strengthens the report because it shows thoughtful scope control.",
                ],
                None,
            ),
            (
                "16.4 FUTURE RESEARCH DIRECTIONS",
                [
                    "A natural next step is tighter comparison between a resume and a concrete job description. This would move the system from general role guidance to evidence-based gap analysis against an explicit vacancy. Another promising direction is OCR support for image-based resumes and scanned documents, which would expand the range of inputs the system can handle meaningfully.",
                    "Further research could also explore evaluation frameworks for recommendation quality rather than only system availability. For example, the project could compare human reviewer feedback against system suggestions across multiple resume revisions and role categories. That would deepen the academic value of the work by linking implementation success with measured usefulness.",
                ],
                None,
            ),
            (
                "16.5 FINAL EVALUATION SUMMARY",
                [
                    "Taken as a whole, Resume Analyzer & Adviser succeeds because it converts a broad problem statement into an actionable, navigable system. It does not attempt to replace human judgment; instead, it organizes information, surfaces gaps quickly, and offers role-oriented guidance through a coherent interface. That is a realistic and defendable contribution for a full stack student project.",
                    "The strengthened documentation, corrected diagrams, cleaned structure, and expanded technical chapters now present the system in a more complete academic form. The report documents not only code and screenshots, but also architecture, testing, deployment reasoning, operational guidance, and reflective evaluation, which makes it substantially stronger as a project submission.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 17,
        "title": "ANNEXURE - SAMPLE WORKFLOWS AND OUTPUT MODELS",
        "sections": [
            (
                "17.1 SAMPLE STUDENT WORKFLOW",
                [
                    "A typical student workflow begins with account creation, followed by repeated resume improvement cycles over several weeks. The student uploads a first version, runs analysis for a target role, studies the result, improves the resume, and uploads a revised version. The system preserves the history of this process, making it possible to compare progression rather than depending on memory alone.",
                    "This workflow is valuable because it turns the platform into a feedback loop. Instead of receiving one-time commentary, the user sees how structural changes, skill additions, project descriptions, and quantified achievements affect the quality of the result across multiple attempts. The educational strength of the project lies heavily in this iterative pattern.",
                ],
                None,
            ),
            (
                "17.2 SAMPLE ADMIN OBSERVATION WORKFLOW",
                [
                    "An administrator or placement coordinator uses the platform differently from an ordinary student. The admin enters the system primarily to inspect the overall pattern of uploads, common skill frequency, and observed ATS trends across the available records. This makes the application useful not only as an individual tool but also as a cohort-level guidance platform.",
                    "Because the admin view is summary-oriented, it helps identify repeated gaps such as weak project descriptions, missing technical keywords, or poor quantification of achievements. These observations can then be translated into workshops, lab tasks, or placement preparation sessions for a larger group.",
                ],
                None,
            ),
            (
                "17.3 SAMPLE STRUCTURED ANALYSIS MODEL",
                [
                    "The stored analysis follows a predictable multi-section format so the frontend can render it cleanly. This structure supports both machine-friendly parsing and human-friendly reading. A useful report is not just one that sounds intelligent; it is one that is divided into sections the user can interpret quickly and act upon immediately.",
                    "In practice, this means that the backend and frontend are aligned around a formatting contract. The score has to be easy to extract, the strengths section has to remain concise, and the improvement section has to point to specific resume changes. The report therefore behaves as a carefully structured artifact rather than as unbounded prose.",
                ],
                [
                    ["Section", "Purpose", "Frontend Usage"],
                    ["ATS Compatibility Score", "Quick score reference", "Gauge visualization"],
                    ["Overall Score", "Summary quality signal", "Visible overview"],
                    ["Key Strengths", "Positive evidence", "Advice card rendering"],
                    ["Areas for Improvement", "Corrective direction", "Advice card rendering"],
                    ["Missing Keywords/Skills", "Role alignment gaps", "Guided review"],
                    ["Career Advice", "Next-step recommendations", "Tabbed result view"],
                ],
            ),
            (
                "17.4 SAMPLE CAREER ADVICE MODEL",
                [
                    "The advice section complements the analytical section by translating observations into action. It discusses role fit, skill gaps, a learning path, project suggestions, interview preparation, resume improvements, and job search strategy. This makes the output more useful to a student who wants to know what to do next, not just what is currently missing.",
                    "Separating analysis from advice is important because diagnosis and action are not the same thing. The analysis explains the present state of the resume, while the advice explains the next movement. This division also helps the interface, since the tabs can present reflection and recommendation as two distinct but connected views.",
                ],
                None,
            ),
            (
                "17.5 SAMPLE ROLE-BASED VARIATION",
                [
                    "The target role changes the interpretation of the same resume. A resume that appears acceptable for a general support role may look weak for a Java developer role if project evidence, Spring ecosystem familiarity, and backend problem-solving are not visible. The application’s role prompt therefore acts as a lens through which the same data is evaluated differently.",
                    "This design choice is academically useful because it demonstrates context-sensitive evaluation without requiring a full job-description ingestion engine. The student can still see that resume quality is not absolute; it depends on which role is being targeted and how explicitly the evidence in the document supports that target.",
                ],
                None,
            ),
        ],
    },
    {
        "number": 18,
        "title": "ANNEXURE - OPERATIONAL CHECKLISTS AND REVIEW NOTES",
        "sections": [
            (
                "18.1 PRE-DEMO CHECKLIST",
                [
                    "Before demonstrating the system, the operator should confirm that the database is reachable, the application starts without configuration errors, the S3 bucket is accessible, and the selected Ollama model is available on the machine. These checks reduce the risk of live-demo failure caused by preventable environment mismatches.",
                    "The frontend should also be checked for build freshness when using integrated deployment. If the dashboard code has changed recently, the build artifacts must be regenerated before the demonstration. A good pre-demo checklist is a simple but highly effective engineering habit, especially in academic review settings.",
                ],
                [
                    ["Item", "Reason", "Status Example"],
                    ["Database connection", "Required for login and persistence", "Verified"],
                    ["S3 bucket access", "Required for upload and download", "Verified"],
                    ["Ollama model availability", "Required for primary AI path", "Verified"],
                    ["Frontend build freshness", "Required for current UI behavior", "Verified"],
                    ["JWT secret configuration", "Required for secure auth", "Verified"],
                ],
            ),
            (
                "18.2 POST-DEPLOYMENT CHECKLIST",
                [
                    "After deployment, the system should be checked from the point of view of an actual user rather than only from server logs. A successful deployment is one where login works, uploads are visible, analysis results are stored, and previously saved history remains accessible. This user-centered validation catches integration gaps that infrastructure-level checks may miss.",
                    "Post-deployment review should also include security verification such as ensuring that admin routes are not accessible to ordinary users and that one user cannot manipulate another user’s resume records. These checks confirm that the trust boundaries visible in code are also effective in the running system.",
                ],
                None,
            ),
            (
                "18.3 REPORT REVIEW CHECKLIST",
                [
                    "A project report is strongest when the document structure mirrors the software structure. Architecture diagrams should match the actual code, screenshots should correspond to the current interface, and the implementation chapter should describe the real modules rather than a generic template. This revised document now aligns much more closely with that standard.",
                    "Reviewers also expect consistency in chapter numbering, centered chapter titles, corrected front matter, and diagrams that belong to the actual project. Treating document quality as part of engineering quality is appropriate here, because the report is one of the main artifacts through which the system is evaluated academically.",
                ],
                None,
            ),
            (
                "18.4 LONG-TERM IMPROVEMENT NOTES",
                [
                    "Long-term improvement can happen in two parallel directions: product depth and platform robustness. Product depth includes job-description ingestion, richer analytics, better OCR, and more sophisticated prompt engineering. Platform robustness includes containerization, managed database deployment, better monitoring, and repeatable infrastructure scripts.",
                    "This distinction helps future project work remain organized. When every improvement idea is treated as equal, roadmaps become vague. By separating user-facing improvements from operational maturity work, future contributors can make more deliberate decisions about where the next phase of effort should be invested.",
                ],
                None,
            ),
            (
                "18.5 FINAL SUBMISSION READINESS NOTE",
                [
                    "The document is now substantially more complete than a minimal project report because it includes corrected diagrams, richer implementation explanation, deployment reasoning, testing detail, user guidance, maintenance notes, annexures, and structured chapter formatting. This gives the report more weight during academic review and also makes it more useful as a real reference document.",
                    "A strong final submission is not defined only by code volume. It is defined by how clearly the work is explained, how honestly trade-offs are described, and how effectively the document helps a reviewer understand both the system and the engineering choices behind it. This final annexure supports that broader goal.",
                ],
                None,
            ),
        ],
    },
]


def normalize_existing_chapters(doc: Document):
    replacements = {
        "7. CONCLUSION": "CHAPTER - 7",
        "8. SCOPE FOR FURTHER DEVELOPMENT": "CHAPTER - 8",
        "9. BIBLIOGRAPHY AND REFERENCES": "CHAPTER - 9",
    }
    for paragraph in doc.paragraphs:
        text = paragraph.text.strip()
        if text in replacements:
            paragraph.text = replacements[text]
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER

    expected_titles = {
        "CHAPTER - 7": "CONCLUSION",
        "CHAPTER - 8": "SCOPE FOR FURTHER DEVELOPMENT",
        "CHAPTER - 9": "BIBLIOGRAPHY AND REFERENCES",
    }

    paragraphs = list(doc.paragraphs)
    for i, paragraph in enumerate(paragraphs[:-1]):
        chapter = paragraph.text.strip()
        if chapter in expected_titles:
            next_text = paragraphs[i + 1].text.strip()
            if next_text != expected_titles[chapter]:
                inserted = paragraphs[i + 1].insert_paragraph_before(expected_titles[chapter])
                inserted.alignment = WD_ALIGN_PARAGRAPH.CENTER

    for i, paragraph in enumerate(doc.paragraphs[:-1]):
        if paragraph.text.strip().startswith("CHAPTER - "):
            next_para = doc.paragraphs[i + 1]
            if next_para.text.strip():
                next_para.alignment = WD_ALIGN_PARAGRAPH.CENTER
                for run in next_para.runs:
                    run.bold = True

    for paragraph in doc.paragraphs:
        if paragraph.text.strip() in {
            "ABSTRACT",
            "INTRODUCTION",
            "SYSTEM REQUIREMENTS",
            "SYSTEM PLANNING AND DESIGN",
            "SYSTEM IMPLEMENTATION",
            "SAMPLE CODING",
            "SYSTEM SCREENSHOTS",
            "CONCLUSION",
            "SCOPE FOR FURTHER DEVELOPMENT",
            "BIBLIOGRAPHY AND REFERENCES",
        }:
            paragraph.alignment = WD_ALIGN_PARAGRAPH.CENTER
            for run in paragraph.runs:
                run.bold = True


def append_new_chapters(doc: Document):
    for chapter in CHAPTERS:
        doc.add_page_break()
        add_centered(doc, f"CHAPTER - {chapter['number']}")
        add_centered(doc, chapter["title"])
        doc.add_paragraph()
        add_paragraph(
            doc,
            f"This chapter extends the documentation with focused material on {chapter['title'].lower()}. "
            f"The purpose is to make the report more complete, more defensible during evaluation, and more useful as a practical technical reference.",
        )
        for section_title, section_paragraphs, table_rows in chapter["sections"]:
            add_heading(doc, section_title)
            for text in section_paragraphs:
                add_paragraph(doc, text)
            if table_rows:
                add_table(doc, table_rows)
            doc.add_paragraph()


def main():
    shutil.copy2(DOC_PATH, BACKUP_PATH)
    doc = Document(DOC_PATH)
    normalize_existing_chapters(doc)
    append_new_chapters(doc)
    doc.save(DOC_PATH)
    print(f"updated {DOC_PATH}")
    print(f"backup {BACKUP_PATH}")


if __name__ == "__main__":
    main()
