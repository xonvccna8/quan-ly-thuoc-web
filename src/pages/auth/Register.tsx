import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { createUserWithEmailAndPassword, updateProfile } from 'firebase/auth';
import { doc, setDoc, Timestamp } from 'firebase/firestore';
import { Link, useNavigate } from 'react-router-dom';
import { auth, db } from '../../config/firebase';
import { Input } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import styles from './Login.module.css'; // Reusing form styles

const registerSchema = z.object({
  displayName: z.string().min(2, "Họ và tên quá ngắn"),
  email: z.string().email({ message: "Email không hợp lệ" }),
  password: z.string().min(6, { message: "Mật khẩu tối thiểu 6 ký tự" }),
  confirmPassword: z.string(),
  role: z.enum(['pharmacist', 'patient'], {
    invalid_type_error: "Vui lòng chọn phân quyền",
    required_error: "Vui lòng chọn phân quyền",
  }),
}).refine((data) => data.password === data.confirmPassword, {
  message: "Mật khẩu xác nhận không khớp",
  path: ["confirmPassword"],
});

type RegisterFormValues = z.infer<typeof registerSchema>;

export const Register: React.FC = () => {
  const navigate = useNavigate();
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: {
      role: 'patient'
    }
  });

  const onSubmit = async (data: RegisterFormValues) => {
    setIsLoading(true);
    setError('');
    try {
      // 1. Create Auth User
      const userCredential = await createUserWithEmailAndPassword(auth, data.email, data.password);
      const user = userCredential.user;

      // 2. Update Display Name in Firebase Auth
      await updateProfile(user, { displayName: data.displayName });

      // 3. Save User Data and Role to Firestore
      await setDoc(doc(db, 'users', user.uid), {
        uid: user.uid,
        email: data.email,
        displayName: data.displayName,
        role: data.role,
        createdAt: Timestamp.now()
      });

      // 4. Force reload to update AuthContext state sync
      window.location.href = data.role === 'pharmacist' ? '/pharmacist/dashboard' : '/patient/prescriptions';
      
    } catch (err: any) {
      console.error("Lỗi đăng ký:", err);
      if (err.code === 'auth/email-already-in-use') {
        setError('Email này đã được sử dụng. Vui lòng đăng nhập.');
      } else {
        setError(`Lỗi hệ thống: ${err.message || 'Không xác định'}`);
      }
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} className={styles.form}>
      {error && <div className={styles.errorAlert}>{error}</div>}
      
      <div className={styles.inputGroup}>
        <Input
          label="Họ và tên"
          placeholder="Nguyễn Văn A"
          {...register('displayName')}
          error={errors.displayName?.message}
        />
      </div>

      <div className={styles.inputGroup}>
        <Input
          label="Email"
          type="email"
          placeholder="nguyenvana@gmail.com"
          {...register('email')}
          error={errors.email?.message}
        />
      </div>

      <div className={styles.roleSelection}>
         <label className={styles.roleLabel}>Đăng ký với vai trò:</label>
         <div className={styles.radioGroup}>
            <label className={styles.radioOption}>
              <input type="radio" value="patient" {...register('role')} />
              <span>Bệnh nhân</span>
            </label>
            <label className={styles.radioOption}>
              <input type="radio" value="pharmacist" {...register('role')} />
              <span>Dược sĩ (Quản trị)</span>
            </label>
         </div>
         {errors.role && <span className={styles.errorMessage}>{errors.role.message}</span>}
      </div>

      <div className={styles.splitRow}>
        <div className={styles.inputGroup}>
          <Input
            label="Mật khẩu"
            type="password"
            placeholder="••••••••"
            {...register('password')}
            error={errors.password?.message}
          />
        </div>
        <div className={styles.inputGroup}>
          <Input
            label="Xác nhận"
            type="password"
            placeholder="••••••••"
            {...register('confirmPassword')}
            error={errors.confirmPassword?.message}
          />
        </div>
      </div>

      <Button type="submit" variant="primary" className={styles.submitBtn} isLoading={isLoading}>
        Tạo tài khoản
      </Button>

      <div className={styles.registerLink}>
        Đã có tài khoản? <Link to="/login">Đăng nhập ngay</Link>
      </div>
    </form>
  );
};
