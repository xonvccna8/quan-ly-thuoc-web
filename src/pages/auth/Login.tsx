import React, { useState } from 'react';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import * as z from 'zod';
import { signInWithEmailAndPassword, signOut } from 'firebase/auth';
import { Link } from 'react-router-dom';
import { auth, db } from '../../config/firebase';
import { doc, getDoc } from 'firebase/firestore';
import { Input } from '../../components/ui/Input';
import { Button } from '../../components/ui/Button';
import styles from './Login.module.css';

const loginSchema = z.object({
  email: z.string().email({ message: "Email không hợp lệ" }),
  password: z.string().min(6, { message: "Mật khẩu tối thiểu 6 ký tự" }),
});

type LoginFormValues = z.infer<typeof loginSchema>;

export const Login: React.FC = () => {
  const [error, setError] = useState('');
  const [isLoading, setIsLoading] = useState(false);

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<LoginFormValues>({
    resolver: zodResolver(loginSchema),
  });

  const onSubmit = async (data: LoginFormValues) => {
    setIsLoading(true);
    setError('');
    try {
      const cred = await signInWithEmailAndPassword(auth, data.email, data.password);
      
      // Kiểm tra xem User Document có tồn tại không
      const userDoc = await getDoc(doc(db, 'users', cred.user.uid));
      if (!userDoc.exists()) {
         await signOut(auth);
         setError("Tài khoản của bạn bị kẹt do lỗi tắc nghẽn database ở lần đăng ký trước. Hãy dùng Email mới để Đăng ký lại hệ thống nhé!");
         return;
      }
      
      const role = userDoc.data().role;
      window.location.href = role === 'pharmacist' ? '/pharmacist/dashboard' : '/patient/prescriptions';
      
    } catch (err: any) {
      console.error(err);
      setError(`Lỗi đăng nhập: ${err.message || 'Không xác định'}`);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <form onSubmit={handleSubmit(onSubmit)} className={styles.form}>
      {error && <div className={styles.errorAlert}>{error}</div>}
      
      <div className={styles.inputGroup}>
        <Input
          label="Email"
          type="email"
          placeholder="admin@tramyte.com"
          {...register('email')}
          error={errors.email?.message}
        />
      </div>

      <div className={styles.inputGroup}>
        <Input
          label="Mật khẩu"
          type="password"
          placeholder="••••••••"
          {...register('password')}
          error={errors.password?.message}
        />
      </div>

      <div className={styles.forgotPassword}>
        <a href="#!">Quên mật khẩu?</a>
      </div>

      <Button type="submit" variant="primary" className={styles.submitBtn} isLoading={isLoading}>
        Đăng nhập
      </Button>

      <div className={styles.registerLink}>
        Chưa có tài khoản? <Link to="/register">Đăng ký ngay</Link>
      </div>
    </form>
  );
};
