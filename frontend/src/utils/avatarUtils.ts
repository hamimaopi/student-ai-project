/**
 * Student avatar mapping utility.
 * Maps Science students: Marcus to Fregley.png, Lena to Lupe Lopez.png, Sue to avatar_sue.png.
 * Maps Math students: Matty to avatar_matty.svg, Melinda to avatar_melinda.svg, Toby to avatar_toby.svg.
 */

export const STUDENT_AVATARS: Record<string, string> = {
  Marcus: '/images/Fregley.png',
  Lena: '/images/Lupe Lopez.png',
  Sue: '/images/avatar_sue.png',
  Matty: '/images/avatar_matty.svg',
  Melinda: '/images/avatar_melinda.svg',
  Toby: '/images/avatar_toby.svg'
};

export function getStudentAvatarUrl(
  studentName?: string | null,
  avatarUrl?: string | null
): string {
  if (studentName) {
    const trimmed = studentName.trim().toLowerCase();
    if (trimmed === 'the class' || trimmed === 'class') {
      return '';
    }
    if (trimmed === 'marcus') {
      return STUDENT_AVATARS.Marcus;
    }
    if (trimmed === 'lena') {
      return STUDENT_AVATARS.Lena;
    }
    if (trimmed === 'sue') {
      return STUDENT_AVATARS.Sue;
    }
    if (trimmed === 'matty') {
      return STUDENT_AVATARS.Matty;
    }
    if (trimmed === 'melinda') {
      return STUDENT_AVATARS.Melinda;
    }
    if (trimmed === 'toby') {
      return STUDENT_AVATARS.Toby;
    }
  }

  if (avatarUrl) {
    const lowerUrl = avatarUrl.toLowerCase();
    if (lowerUrl.includes('marcus') || lowerUrl.includes('fregley')) {
      return STUDENT_AVATARS.Marcus;
    }
    if (lowerUrl.includes('lena') || lowerUrl.includes('lupe')) {
      return STUDENT_AVATARS.Lena;
    }
    if (lowerUrl.includes('sue')) {
      return STUDENT_AVATARS.Sue;
    }
    if (lowerUrl.includes('matty')) {
      return STUDENT_AVATARS.Matty;
    }
    if (lowerUrl.includes('melinda')) {
      return STUDENT_AVATARS.Melinda;
    }
    if (lowerUrl.includes('toby')) {
      return STUDENT_AVATARS.Toby;
    }
    return avatarUrl;
  }

  return STUDENT_AVATARS.Sue;
}

