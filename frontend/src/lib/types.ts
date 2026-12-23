// Shapes returned by the public / student API.

export type CourseStatus = 'DRAFT' | 'ACTIVE' | 'COMPLETED' | 'ARCHIVED'
export type Course = {
  id: string
  title: string
  description: string
  createTime: string | null
  thumbnailLink: string | null
  price: number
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
  freePreview: boolean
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
  source: 'FREE' | 'PAYMENT' | 'ADMIN_GRANT' | 'ACCESS_CODE'
  enrolledAt: string
  completedLessons: number
  lastLessonId: string | null
}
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
export type OwnerProfile = { id: string; name: string; headline: string | null; biography: string | null; photoUrl: string | null; cvUrl: string | null; linkedinUrl: string | null; githubUrl: string | null }
export type Project = { id: string; title: string; description: string | null; imagePath: string | null; projectUrl: string | null; repoUrl: string | null; technologies: string[] }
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
export type Assignment = {
  id: string
  lessonId: string
  title: string
  instructions: string
  language: string
  starterCode: string | null
  solution: string | null
  solutionExplanation: string | null
  submissions: Submission[]
}
export type LessonExtras = { lessonId: string; resources: LessonResource[]; assignments: Assignment[]; canSubmit: boolean }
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
