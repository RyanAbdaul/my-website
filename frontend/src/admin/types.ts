import type { Project as PublicProject } from '@/lib/types'
// Shapes returned by the backend's admin endpoints.
import type { AssignmentExample, ExtraOffer, PriceLine, ProjectFile, RequestStatus, ServiceKind } from '@/lib/types'

export type CourseStatus = 'DRAFT' | 'COMING_SOON' | 'ACTIVE' | 'PAUSED' | 'ON_HOLD' | 'COMPLETED' | 'ARCHIVED'
export type AccessSource = 'FREE' | 'PAYMENT' | 'ADMIN_GRANT' | 'ACCESS_CODE' | 'PATH'
export type PaymentMethod = 'INSTAPAY' | 'VODAFONE_CASH'
export type PaymentStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'REFUNDED'

export type Page<T> = { items: T[]; page: number; size: number; totalItems: number; totalPages: number }

export type AdminCourse = {
  id: string
  title: string
  description: string
  createTime: string | null
  thumbnailLink: string | null
  /** Alone. 0 and not `free`: sold only with a paid path. */
  price: number
  free: boolean
  alwaysFree: boolean
  status: CourseStatus
  lessonCount: number
  totalMinutes: number
  enrollmentCount: number
}

export type CourseInput = {
  title: string
  description: string
  price: number
  thumbnailLink: string | null
  status: CourseStatus
  /** This many videos from the start are free to watch. */
  freeLessons: number
  /** Stays free in a paid path. */
  alwaysFree: boolean
}

export type Lesson = {
  id: string
  courseId: string
  unitId: string | null
  title: string
  videoLink: string | null
  durationMinutes: number | null
  /** Marked by hand as free; `free` also counts its unit and the first videos of the course. */
  freePreview: boolean
  free: boolean
  orderIndex: number | null
  resourceCount?: number
  assignmentCount?: number
  draft?: boolean
}
export type Unit = { id: string; sectionId: string; title: string; description: string | null; orderIndex: number; freePreview: boolean; lessons: Lesson[] }
export type Section = { id: string; courseId: string; title: string; description: string | null; orderIndex: number; units: Unit[] }
export type Curriculum = { courseId: string; courseTitle: string; sections: Section[]; unassignedLessons: Lesson[] }

export type LessonInput = {
  title: string
  videoLink: string | null
  durationMinutes: number | null
  freePreview: boolean
  position?: number | null
  draft?: boolean
}

export type CourseEnrollment = {
  enrollmentId: string
  studentId: string
  studentName: string
  studentEmail: string | null
  source: AccessSource
  enrolledAt: string
}

export type StudentRow = { id: string; name: string; email: string; joinedAt: string | null; admin: boolean; enrollmentCount: number }
export type StudentEnrollment = {
  enrollmentId: string
  courseId: string
  courseTitle: string
  source: AccessSource
  enrolledAt: string
  completedLessons: number
  totalLessons: number
}
export type PaymentView = {
  id: string
  courseId: string | null
  courseTitle: string
  amount: number
  currency: string
  method: PaymentMethod
  status: PaymentStatus
  createdAt: string
  reviewedAt: string | null
}
export type StudentDetail = {
  student: { id: string; name: string; email: string; joinedAt: string | null; admin: boolean }
  enrollments: StudentEnrollment[]
  payments: PaymentView[]
}

export type AdminPayment = {
  id: string
  studentId: string | null
  studentName: string
  studentEmail: string
  courseId: string | null
  /** Set when a student bought a path or a package. */
  pathId: string | null
  /** Set when a client paid for a service instead of a course. */
  serviceRequestId: string | null
  courseTitle: string
  amount: number
  currency: string
  method: PaymentMethod
  senderAccount: string
  contactPhone: string
  studentNote: string | null
  receiptUrl: string
  status: PaymentStatus
  adminNote: string | null
  refundReference: string | null
  createdAt: string
  reviewedAt: string | null
  refundedAt: string | null
}

export type PaymentStats = {
  pending: number
  approved: number
  rejectedAwaitingRefund: number
  refunded: number
  pendingAmount: number
  revenueTotal: number
  revenueLast30Days: number
  currency: string
}
export type Dashboard = { students: number; newStudentsLast7Days: number; enrollments: number; courses: number; payments: PaymentStats; pendingSubmissions: number }

export type AccessCode = {
  id: string
  code: string
  courseId: string
  courseTitle: string
  maxRedemptions: number | null
  redemptions: number
  expiresAt: string | null
  note: string | null
  active: boolean
  usable: boolean
  createdAt: string
}

export type AdminNotification = { id: string; type: string; title: string; body: string | null; link: string | null; read: boolean; createdAt: string }

export type Article = {
  id: string
  title: string
  content: string
  createTime: string
  tags: string[]
  draft: boolean
  youtubeId: string | null
  courseId: string | null
  courseTitle: string | null
}
export type TodayItem = { kind: string; title: string; subtitle: string | null; since: string; dueBy: string | null; link: string }
export type Today = { waiting: TodayItem[]; drafts: TodayItem[]; lastBackup: { finishedAt: string; ok: boolean; detail: string } | null }
export type SavedReply = { id: string; title: string; body: string }
export type YouTubeVideo = { youtubeId: string; url: string; title: string | null; isShort: boolean }
export type PinKind = 'COURSE' | 'ARTICLE' | 'SHORT' | 'EVENT' | 'ANNOUNCEMENT'
export type Pin = { id: string; kind: PinKind; targetId: string | null; title: string; link: string | null; onHome: boolean; until: string | null; visible: boolean }
export type TrashedItem = { kind: string; id: string; title: string; deletedAt: string }
/** `name` when there is an account behind it; `visitor` ties together one visit without an account. */
export type LogRow = { id: string; at: string; kind: string; action: string; item: string | null; actor: string | null; name: string | null; visitor: string | null; address: string | null; device: string | null; path: string | null; status: number | null }
export type PushSettings = { publicKey: string; devices: { id: string; endpoint: string; device: string; createdAt: string }[] }
export type AdminEvent = {
  id: string
  title: string
  description: string | null
  startsAt: string
  startsAtCairo: string
  endsAt: string
  durationMinutes: number
  capacity: number | null
  signups: number
  cancelled: boolean
  draft: boolean
  joinUrl: string | null
  recordingUrl: string | null
}
export type AdminEventDetail = {
  event: AdminEvent
  guests: { studentId: string; name: string; email: string; signedUpAt: string; reminded: boolean }[]
  remindersReady: boolean
}
export type Tag = { id: string; name: string }
export type LinkedInConnection = { configured: boolean; connected: boolean; personUrn: string | null; expiresAt: string | null }
export type LinkedInPublication = { articleId: string; status: string; linkedInPostUrn: string | null; failureMessage: string | null; publishedAt: string | null }

export type Project = PublicProject & { displayOrder: number }
export type Certificate = { id: string; title: string; issuer: string | null; issuedDate: string | null; imagePath: string; displayOrder: number }
export type WorkExperience = {
  id: string
  company: string
  role: string
  startDate: string
  endDate: string | null
  summary: string
  highlights: string[]
  displayOrder?: number
}
export type { OwnerProfile } from '@/lib/types'

export type ResourceItem = { id: string; title: string; url: string | null; fileName: string | null; fileSize: number | null; downloadUrl: string | null }
export type AdminAssignment = {
  id: string
  lessonId: string
  title: string
  instructions: string
  examples: AssignmentExample[]
  checks: { before: string; typed: string; after: string }[]
  language: string
  starterCode: string | null
  solution: string | null
  solutionExplanation: string | null
  orderIndex: number
  submissions: number
  pendingSubmissions: number
}
export type AdminLessonExtras = { lessonId: string; lessonTitle: string; resources: ResourceItem[]; assignments: AdminAssignment[] }
export type SubmissionStatus = 'PENDING' | 'APPROVED' | 'NEEDS_WORK'
export type CheckResult = 'WAITING' | 'PASSED' | 'PASSED_LOOSELY' | 'FAILED' | 'UNCHECKED'
type RunResult = 'PASSED' | 'PASSED_LOOSELY' | 'FAILED'
export type CheckCase = {
  result: RunResult
  before: string | null
  typed: string | null
  error: string | null
  lines: { what: string; expected: string; got: string; result: RunResult; hint: string | null }[]
}
/** `notes`: the small differences that were forgiven. `reason`: why nothing could be checked. */
export type CodeCheck = { reason: string | null; notes?: string[]; cases: CheckCase[] }
export type SubmissionRow = {
  id: string
  status: SubmissionStatus
  checkResult: CheckResult
  submittedAt: string
  reviewedAt: string | null
  feedbackDueBy: string
  studentId: string
  studentName: string
  studentEmail: string | null
  assignmentId: string
  assignmentTitle: string
  lessonId: string
  lessonTitle: string
  courseId: string
  courseTitle: string
  attempt: number
}
export type SubmissionAttempt = { id: string; code: string; status: SubmissionStatus; feedback: string | null; submittedAt: string }
export type SubmissionDetail = {
  submission: SubmissionRow
  code: string
  studentNote: string | null
  feedback: string | null
  correctedSolution: string | null
  instructions: string
  language: string
  modelSolution: string | null
  solutionExplanation: string | null
  previousAttempts: SubmissionAttempt[]
  check: CodeCheck | null
}

export type ServiceRequest = {
  id: string
  service: ServiceKind
  packageEn: string | null
  packageAr: string | null
  plan: string | null
  fullName: string
  phone: string
  email: string
  description: string
  sampleUrl: string | null
  usdToEgp: number | null
  lines: PriceLine[]
  amountDue: number | null
  files: ProjectFile[]
  status: RequestStatus
  adminNote: string | null
  createdAt: string
  previewUrl: string | null
  waitingFor: string | null
  included: string | null
  changeRounds: number | null
  changeRoundsUsed: number
  deliveryDate: string | null
  refundRule: string | null
  onHold: boolean
  holdReason: string | null
  plannedUpdates: number
  late: boolean
  agreedAt: string | null
  /** The client's last words have no answer yet. */
  unanswered: boolean
}
export type ServicePrices = {
  usdToEgp: number
  rateUpdatedAt: string
  plans: { code: string; vcpu: number; ramGb: number; diskGb: number; usdMonth: number; usdSetup: number; usdBackup: number; active: boolean }[]
  extras: AdminExtra[]
}
export type AdminExtra = Omit<ExtraOffer, 'atCost'> & { price: number; currency: 'USD' | 'EGP'; adds: 'BACKUP' | 'SERVER' | null; provider: string | null; active: boolean; custom: boolean; forHosting: boolean }
/** `translation` is null while it is missing. */
export type ContentText = { kind: string; text: string; to: 'ar' | 'en'; translation: string | null }

/** A path as the admin edits it. */
export type PathStatus = Exclude<CourseStatus, 'ARCHIVED'>
export type AdminPath = { id: string; title: string; description: string; status: PathStatus; kind: 'PATH' | 'PACKAGE'; price: number; forSale: boolean; owners: number; courseIds: string[] }
/** The end of a course. `boss` is an id of lib/bossCatalog.ts, `scene` a colour of the map; null: the site picks one. */
export type CourseEnd = { boss: string | null; scene: string | null; project: { title: string; instructions: string } | null }
export type ProjectRow = { id: string; status: SubmissionStatus; submittedAt: string; reviewedAt: string | null; feedbackDueBy: string; studentId: string; studentName: string; studentEmail: string | null; courseId: string; courseTitle: string; projectTitle: string; boss: string | null; attempt: number }
export type ProjectDetail = {
  submission: ProjectRow; repoUrl: string; liveUrl: string | null; studentNote: string | null; feedback: string | null; instructions: string
  previousAttempts: { id: string; repoUrl: string; liveUrl: string | null; status: SubmissionStatus; feedback: string | null; submittedAt: string }[]
}
