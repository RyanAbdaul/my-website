// Shapes returned by the public / student API.
import type { Level, Task } from './duel'

export type CourseStatus = 'DRAFT' | 'COMING_SOON' | 'ACTIVE' | 'PAUSED' | 'ON_HOLD' | 'COMPLETED' | 'ARCHIVED'
export type Course = {
  id: string
  title: string
  description: string
  createTime: string | null
  thumbnailLink: string | null
  /** What it costs alone. 0 and not `free`: it is sold only with a path. Read both with lib/format.ts. */
  price: number
  /** Missing from an older server, which had no paid paths. */
  free?: boolean
  status: CourseStatus
  lessonCount: number
  totalMinutes: number
}
export type Lesson = {
  id: string
  courseId: string
  unitId: string | null
  title: string
  videoLink: string | null
  durationMinutes: number | null
  /** Anyone can watch it, without an account. */
  free: boolean
  orderIndex: number | null
  locked: boolean
  resourceCount?: number
  assignmentCount?: number
}
export type Unit = { id: string; title: string; description: string | null; orderIndex: number; lessons: Lesson[] }
export type Section = { id: string; title: string; description: string | null; orderIndex: number; units: Unit[] }
export type Review = { id: string; studentName: string; courseId: string; rating: number; comment: string | null; createTime: string }
export type CourseProgress = { completedLessonIds: string[]; lastLessonId: string | null }
export type MyCourse = {
  course: Course
  source: 'FREE' | 'PAYMENT' | 'ADMIN_GRANT' | 'ACCESS_CODE' | 'PATH'
  enrolledAt: string
  completedLessons: number
  lastLessonId: string | null
}
/** Something the student should know: a review or a decision about a payment. `subject` is an assignment or a course. */
export type NewsKind = 'ANSWER_APPROVED' | 'ANSWER_NEEDS_WORK' | 'PROJECT_APPROVED' | 'PROJECT_NEEDS_WORK' | 'PAYMENT_APPROVED' | 'PAYMENT_REJECTED' | 'PAYMENT_REFUNDED'
export type NewsItem = { id: string; kind: NewsKind; subject: string; link: string; read: boolean; createdAt: string }
/** This week's videos and answers; `total` is everything ever done. */
export type LearningWeek = { goal: number; videos: number; answers: number; total: number }
export type CourseCertificate = { id: string; studentName: string; courseId: string; courseTitle: string; lessonCount: number; issuedAt: string }
// Feeds (YouTube Shorts)
export type PageOf<T> = { items: T[]; page: number; size: number; totalItems: number; totalPages: number }
export type FeedShort = {
  id: string
  youtubeId: string
  title: string
  tags: string[]
  course: { id: string; title: string } | null
  publishedAt: string
  commentCount: number
}
export type FeedTag = { tag: string; count: number }
export type FeedComment = { id: string; shortId: string; authorName: string; body: string; createdAt: string }
export type PaymentMethod = 'INSTAPAY' | 'VODAFONE_CASH'
export type PaymentStatus = 'PENDING' | 'APPROVED' | 'REJECTED' | 'REFUNDED'
export type MyPayment = {
  id: string
  courseId: string | null
  /** Instead of a course: a path or a package. `courseTitle` is its title then. */
  pathId?: string | null
  courseTitle: string
  amount: number
  currency: string
  method: PaymentMethod
  status: PaymentStatus
  adminNote: string | null
  createdAt: string
  reviewedAt: string | null
}
export type PaymentMethodInfo = {
  method: PaymentMethod
  label: string
  receiver: string | null
  receiverPhone: string | null
  qrUrl: string | null
  accountName: string | null
  senderAccountLabel: string
  senderAccountHint: string
  instructions: string
}
export type PaymentOptions = { currency: string; reviewTime: string; methods: PaymentMethodInfo[] }
/** With a `youtubeId` it is a video reflection. */
export type Article = { id: string; title: string; content: string; createTime: string; tags: string[]; draft: boolean; youtubeId: string | null; courseId: string | null; courseTitle: string | null }
export type Pin = { id: string; kind: 'COURSE' | 'ARTICLE' | 'SHORT' | 'EVENT' | 'ANNOUNCEMENT'; targetId: string | null; title: string; link: string | null; onHome: boolean }
export type SiteEvent = {
  id: string
  title: string
  description: string | null
  startsAt: string
  endsAt: string
  capacity: number | null
  signups: number
  signedUp: boolean
  cancelled: boolean
  joinUrl: string | null
  recordingUrl: string | null
}
export type Tag = { id: string; name: string }
/** How the photo stands on the About page, in % of its square place: at size 100 the whole photo fits, `x` is its middle, `y` its bottom edge. */
export type PhotoPlace = { size: number; x: number; y: number }
export const PHOTO_PLACE: PhotoPlace = { size: 100, x: 50, y: 100 }
export type OwnerProfile = { id: string; name: string; headline: string | null; biography: string | null; photoUrl: string | null; photoPlace: PhotoPlace; animatedTimeline: boolean; cvUrl: string | null; linkedinUrl: string | null; githubUrl: string | null }
export type Project = {
  id: string; title: string; description: string | null; imagePath: string | null; projectUrl: string | null; repoUrl: string | null; technologies: string[]
  /** For its own page. What is empty doesn't show. */
  role: string | null; startedOn: string | null; finishedOn: string | null; purpose: string | null; highlights: string[]; features: string[]; howBuilt: string | null; challenge: string | null; learned: string | null; screenshots: string[]; videoUrl: string | null
}
export type Certificate = { id: string; title: string; issuer: string | null; issuedDate: string | null; imagePath: string }
export type WorkExperience = { id: string; company: string; role: string; startDate: string; endDate: string | null; summary: string; highlights: string[] }

export type SubmissionStatus = 'PENDING' | 'APPROVED' | 'NEEDS_WORK'
export type LessonResource = { id: string; title: string; url: string | null; fileName: string | null; fileSize: number | null; downloadUrl: string | null }
export type Submission = {
  id: string
  assignmentId: string
  code: string
  studentNote: string | null
  status: SubmissionStatus
  feedback: string | null
  correctedSolution: string | null
  submittedAt: string
  reviewedAt: string | null
  feedbackDueBy: string
}
/** `input` is null when nothing goes in, `explanation` when the output speaks for itself. */
export type AssignmentExample = { input: string | null; output: string; explanation: string | null }
export type Assignment = {
  id: string
  lessonId: string
  title: string
  level: Level
  instructions: string
  examples: AssignmentExample[]
  language: string
  starterCode: string | null
  solution: string | null
  solutionExplanation: string | null
  submissions: Submission[]
}
/** The Assignments tab: courses, their classes (videos) with assignments, and how every attempt went. */
export type BoardTask = Task & { title: string; language: string }
export type BoardClass = { lessonId: string; title: string; sectionTitle: string; assignments: BoardTask[] }
export type BoardCourse = { courseId: string; title: string; thumbnailLink: string | null; classes: BoardClass[] }
export type LessonExtras = { lessonId: string; lessonTitle: string; courseId: string; courseTitle: string; resources: LessonResource[]; assignments: Assignment[]; canSubmit: boolean }
export type MyAssignment = {
  assignmentId: string
  assignmentTitle: string
  lessonId: string
  lessonTitle: string
  courseId: string
  courseTitle: string
  attempts: number
  latest: Submission
}

export type ServiceKind = 'WEBSITE_CODE' | 'WEBSITE_HANDOVER' | 'WEBSITE_MANAGED' | 'HOST_FRONTEND' | 'HOST_WEBSITE' | 'HOST_DATABASE' | 'BUG_FIX' | 'FEATURE' | 'CUSTOM'
export type PricePeriod = 'MONTH' | 'YEAR' | 'ONCE'
/** Prices in pounds. `extras` holds what each extra costs together with this plan. */
export type ServicePlan = { code: string; vcpu: number; ramGb: number; diskGb: number; usdMonth: number; monthly: number; setup: number; extras: Record<string, number> }
/** `atCost`: another company's price, with nothing added. `choice`: only one extra with the same value can be chosen. */
export type ExtraOffer = {
  code: string
  period: PricePeriod
  atCost: boolean
  choice: string | null
  group: ExtraGroup
  /** The technical name, shown small under the plain one. */
  techName: string | null
  nameEn: string
  nameAr: string
  textEn: string | null
  textAr: string | null
  /** When it is worth it, and when it isn't. */
  adviceEn: string | null
  adviceAr: string | null
  /** The same for an online clothes shop. */
  exampleEn: string | null
  exampleAr: string | null
  /** The smallest server it is recommended for. */
  recommendedFrom: string | null
}
export type ExtraGroup = 'CARE' | 'DATABASE' | 'SAFETY' | 'VISITORS' | 'FEATURES'
/** A ready-made service. `hosted`: a website with a server to choose. The lists hold codes of extras. */
export type ServicePackage = {
  id: string
  area: 'WEBSITE' | 'BUSINESS' | 'CODE'
  icon: string
  titleEn: string
  titleAr: string
  techName: string | null
  textEn: string
  textAr: string
  explainEn: string | null
  explainAr: string | null
  /** One on each line. */
  featuresEn: string | null
  featuresAr: string | null
  hosted: boolean
  /** In pounds, without a server: 0 is free, null means after a look. */
  price: number | null
  plan: string | null
  selected: string[]
  recommended: string[]
  free: string[]
  active: boolean
}
/** Which extras fit a service, and whether it runs on a server the client pays for. */
export type ServiceOffer = { kind: ServiceKind; server: 'NONE' | 'OPTIONAL' | 'REQUIRED'; extras: string[] }
/** `withoutServer`: extras that cost the same with any server, and without one. */
export type ServiceOffers = { usdToEgp: number; rateUpdatedAt: string; plans: ServicePlan[]; extras: ExtraOffer[]; withoutServer: Record<string, number>; services: ServiceOffer[]; packages: ServicePackage[] }
/** With its name in both languages. */
export type PriceLine = { code: string; period: PricePeriod; egp: number; en: string; ar: string }
export type RequestReceipt = { id: string; lines: PriceLine[]; amountDue: number | null }
/** `amount` is null when there is nothing to pay. The newest payment comes first. */
export type ServicePayment = { service: ServiceKind; packageEn: string | null; packageAr: string | null; plan: string | null; amount: number | null; currency: string; payments: MyPayment[] }

/** What a bill says: what someone has, and every approved payment, the newest first. `due`: what is still open. */
export type Bill = { title: string; lines: { name: string; cost: string }[]; payments: MyPayment[]; due?: number | null; name?: string | null }

export type RequestStatus = 'NEW' | 'CONTACTED' | 'AGREED' | 'IN_PROGRESS' | 'REVIEW' | 'DONE' | 'DECLINED'
export type ProjectFile = { name: string; size: number; url: string }
export type ProjectMessage = { id: string; fromClient: boolean; problem: boolean; body: string; answered: boolean; createdAt: string; files: ProjectFile[] }
export type ProjectTerms = { included: string; changeRounds: number | null; changeRoundsUsed: number; deliveryDate: string | null; refundRule: string | null; agreedAt: string | null }
export type ChangeStatus = 'REQUESTED' | 'OFFERED' | 'BUILDING' | 'DELIVERED' | 'DECLINED'
/** Something added later: asked for by the client, or offered to them. `dueNow` and `monthly` (of the whole project) are there until it is decided. */
export type ProjectChange = { id: string; fromClient: boolean; status: ChangeStatus; title: string | null; note: string | null; plan: string | null; lines: PriceLine[]; dueNow: number | null; monthly: number | null; createdAt: string }
export type ChangePreview = { lines: PriceLine[]; dueNow: number; monthly: number }
/** What a client sees behind their private link. */
export type ClientProject = {
  service: ServiceKind
  /** The ready-made service it started from. */
  packageEn: string | null
  packageAr: string | null
  plan: string | null
  status: RequestStatus
  createdAt: string
  description: string
  lines: PriceLine[]
  previewUrl: string | null
  waitingFor: string | null
  terms: ProjectTerms | null
  messages: ProjectMessage[]
  /** Newest first. */
  changes: ProjectChange[]
  freeExtras: string[]
  /** The account that sent the request lists it under My projects. */
  inAccount: boolean
  /** A pause on top of the step in `status`. */
  onHold: boolean
  holdReason: string | null
  /** Roughly how many parts the work has; each update fills one. */
  plannedUpdates: number
  /** What is done so far, newest first. */
  updates: ProjectUpdate[]
  /** NONE: free work. LOCKED: until they agree to the list. */
  payment: 'NONE' | 'LOCKED' | 'OPEN'
  /** What there will be to pay, if that is known already. */
  lockedAmount: number | null
}
export type ProjectUpdate = { id: string; text: string; createdAt: string }
/** `toAgree`: the terms wait for a yes. */
export type MyProject = { id: string; service: ServiceKind; packageEn: string | null; packageAr: string | null; plan: string | null; status: RequestStatus; createdAt: string; waitingFor: string | null; toAgree: boolean; amountDue: number | null; offers: number; newMessage: boolean; onHold: boolean }
