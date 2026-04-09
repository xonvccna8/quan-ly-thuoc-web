import { z } from 'zod';
const schema = z.object({
  role: z.enum(['pharmacist', 'patient'], { errorMap: () => ({ message: 'Vui lòng chọn phân quyền' }) }),
});
