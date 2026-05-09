const SOFTWARE_SKILLS = [
  'Java', 'Spring Boot', 'Spring Security', 'Hibernate', 'JPA', 'Maven', 'Gradle',
  'Python', 'Django', 'Flask', 'FastAPI',
  'JavaScript', 'TypeScript', 'React', 'Angular', 'Vue', 'Node.js', 'Express',
  'Docker', 'Kubernetes', 'AWS', 'Azure', 'GCP', 'S3', 'EC2', 'Lambda',
  'PostgreSQL', 'MySQL', 'MongoDB', 'Redis', 'Elasticsearch', 'SQL',
  'Git', 'GitHub', 'CI/CD', 'Jenkins', 'GitHub Actions',
  'REST', 'GraphQL', 'Microservices', 'Kafka', 'RabbitMQ',
  'Linux', 'Bash', 'Terraform', 'Ansible',
  'HTML', 'CSS', 'Tailwind', 'Bootstrap',
  'JWT', 'OAuth', 'Spring Cloud', 'DevOps', 'Agile', 'Scrum',
];

const MECHANICAL_SKILLS = [
  'AutoCAD', 'SolidWorks', 'CATIA', 'Creo', 'ANSYS', 'MATLAB', 'Simulink',
  'CAD', 'CAM', 'CAE', 'GD&T', 'DFMEA', 'PFMEA',
  'Lean Manufacturing', 'Six Sigma', 'Quality Control', 'Quality Assurance',
  'Root Cause Analysis', 'Production Planning', 'Maintenance',
  'Thermodynamics', 'Fluid Mechanics', 'Heat Transfer', 'Hydraulics', 'Pneumatics',
  'CNC', 'PLC', 'Welding', 'Vehicle Dynamics', 'Powertrain', 'Engine Testing',
  'Brake Systems', 'Suspension', 'Manufacturing', 'Design Validation',
];

const POSITIVE_SECTION_RE = /(key strengths|detected skills|core skills|strengths)/i;
const NEGATIVE_LINE_RE = /(missing|weakly represented|not evident|include important|review fundamentals|high priority|choose one project specifically|add credible evidence)/i;

function normalizeRole(targetRole = '') {
  return targetRole.toLowerCase();
}

function isMechanicalRole(targetRole = '') {
  const role = normalizeRole(targetRole);
  return ['mechanical', 'automobile', 'automotive', 'vehicle', 'manufacturing', 'production', 'quality']
    .some((token) => role.includes(token));
}

function getSkillCatalog(targetRole = '') {
  return isMechanicalRole(targetRole)
    ? [...MECHANICAL_SKILLS, ...SOFTWARE_SKILLS]
    : [...SOFTWARE_SKILLS, ...MECHANICAL_SKILLS];
}

function getPositiveEvidenceText(text) {
  const sections = parseSections(text);
  const positiveSections = sections.filter((section) => POSITIVE_SECTION_RE.test(section.title));
  if (positiveSections.length) {
    return positiveSections
      .map((section) => `${section.title}\n${section.content}`)
      .join('\n');
  }

  return text
    .split('\n')
    .filter((line) => line.trim() && !NEGATIVE_LINE_RE.test(line))
    .join('\n');
}

/**
 * Extracts a numeric score (e.g. "7/10", "Score: 8", "8 out of 10") from AI text.
 * Returns a number 0-10, or null if not found.
 */
export function extractScore(text) {
  if (!text) return null;
  const patterns = [
    /(\d+(?:\.\d+)?)\s*\/\s*10/i,
    /score[:\s]+(\d+(?:\.\d+)?)/i,
    /(\d+(?:\.\d+)?)\s+out\s+of\s+10/i,
    /(\d+(?:\.\d+)?)\s*\/10/i,
  ];
  for (const re of patterns) {
    const match = text.match(re);
    if (match) {
      const value = parseFloat(match[1]);
      if (value >= 0 && value <= 10) return value;
    }
  }
  return null;
}

/**
 * Extracts likely detected skills from positive-evidence sections only.
 * This avoids showing "missing skills" recommendations as if they were detected.
 */
export function extractSkills(text, targetRole = '') {
  if (!text) return [];

  const sourceText = getPositiveEvidenceText(text);
  const knownSkills = getSkillCatalog(targetRole);
  const found = [];

  for (const skill of knownSkills) {
    const pattern = new RegExp(`(^|\\W)${skill.replace('.', '\\.')}($|\\W)`, 'i');
    if (pattern.test(sourceText) && !found.includes(skill)) {
      found.push(skill);
    }
  }

  return found;
}

/**
 * Splits advice text into named sections based on numbered headings.
 * Returns array of { title, content } objects.
 */
export function parseSections(text) {
  if (!text) return [];
  const lines = text.split('\n');
  const sections = [];
  let current = null;

  for (const line of lines) {
    const heading = line.match(/^(\d+)\.\s+(.+)/);
    if (heading) {
      if (current) sections.push(current);
      current = { title: heading[2].replace(/[*_]/g, '').trim(), content: '' };
    } else if (current) {
      current.content += line + '\n';
    }
  }

  if (current) sections.push(current);

  if (sections.length === 0 && text.trim()) {
    sections.push({ title: 'Analysis', content: text });
  }

  return sections;
}
