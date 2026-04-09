import React from 'react';
import { Outlet, Navigate } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import styles from './Layout.module.css';
import heroImg from '../assets/hero.png';
import logoImg from '../assets/logo.png';

export const AuthLayout: React.FC = () => {
  const { currentUser, userData, loading } = useAuth();

  if (loading) {
    return <div className={styles.loader}>Đang tải...</div>;
  }

  // Already logged in, redirect to correct role dashboard
  if (currentUser && userData) {
    if (userData.role === 'pharmacist') return <Navigate to="/pharmacist/dashboard" replace />;
    if (userData.role === 'patient') return <Navigate to="/patient/prescriptions" replace />;
  }

  return (
    <div className={styles.authContainer}>
      <div className={styles.authSplitPane}>
        {/* Left Side: Hero Image and Welcome */}
        <div className={styles.authHero}>
           <img src={heroImg} alt="Healthcare" className={styles.heroBackground} />
           <div className={styles.heroOverlay}>
              <div className={styles.heroTextCard}>
                <h1>Trạm Y Tế Số</h1>
                <p>Nền tảng quản lý kho thuốc an toàn, khoa học, và chính xác tuyệt đối.</p>
              </div>
           </div>
        </div>
        
        {/* Right Side: Login Form */}
        <div className={styles.authFormSide}>
           <div className={styles.authBox}>
              <div className={styles.logoArea}>
                <img src={logoImg} alt="Appyte Logo" className={styles.logoImage} />
                <h2>APPYTE</h2>
              </div>
              <p className={styles.subtitle}>Hệ thống Quản lý Thuốc thông minh</p>
              <Outlet />
           </div>
        </div>
      </div>
    </div>
  );
};
