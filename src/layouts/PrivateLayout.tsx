import React from 'react';
import { Navigate, Outlet, Link, useLocation } from 'react-router-dom';
import { useAuth } from '../contexts/AuthContext';
import { LogOut, Home, Package, Activity, FileText, Settings, HeartPulse } from 'lucide-react';
import { auth } from '../config/firebase';
import styles from './Layout.module.css';
import logoImg from '../assets/logo.png';

interface PrivateLayoutProps {
  allowedRoles: ('pharmacist' | 'patient')[];
}

export const PrivateLayout: React.FC<PrivateLayoutProps> = ({ allowedRoles }) => {
  const { currentUser, userData, loading } = useAuth();
  const location = useLocation();

  if (loading) {
    return <div className={styles.loader}>Đang tải dữ liệu...</div>;
  }

  if (!currentUser || !userData) {
    return <Navigate to="/login" state={{ from: location }} replace />;
  }

  if (!allowedRoles.includes(userData.role)) {
    // Unauthorized role
    return <Navigate to={userData.role === 'pharmacist' ? '/pharmacist/dashboard' : '/patient/prescriptions'} replace />;
  }

  const handleLogout = () => {
    auth.signOut();
  };

  const pharmacistMenu = [
    { name: 'Tổng quan', path: '/pharmacist/dashboard', icon: <Home size={20} /> },
    { name: 'Kho Thuốc', path: '/pharmacist/medicines', icon: <Package size={20} /> },
    { name: 'Nhập / Xuất', path: '/pharmacist/inventory', icon: <Activity size={20} /> },
    { name: 'Báo cáo', path: '/pharmacist/reports', icon: <FileText size={20} /> },
  ];

  const patientMenu = [
    { name: 'Đơn thuốc của tôi', path: '/patient/prescriptions', icon: <HeartPulse size={20} /> },
    { name: 'Hồ sơ', path: '/patient/profile', icon: <Settings size={20} /> },
  ];

  const menu = userData.role === 'pharmacist' ? pharmacistMenu : patientMenu;

  return (
    <div className={styles.appContainer}>
      {/* Sidebar */}
      <aside className={styles.sidebar}>
        <div className={styles.sidebarHeader}>
          <img src={logoImg} alt="Logo" className={styles.logoIconMini} />
          <span className={styles.brandName}>APPYTE</span>
        </div>
        
        <nav className={styles.navMenu}>
          {menu.map((item) => (
            <Link 
              key={item.path} 
              to={item.path} 
              className={`${styles.navItem} ${location.pathname.startsWith(item.path) ? styles.active : ''}`}
            >
              {item.icon}
              <span>{item.name}</span>
            </Link>
          ))}
        </nav>

        <div className={styles.sidebarFooter}>
          <div className={styles.userInfo}>
            <div className={styles.avatar}>{userData.displayName?.charAt(0) || 'U'}</div>
            <div className={styles.userDetails}>
              <span className={styles.userName}>{userData.displayName}</span>
              <span className={styles.userRole}>{userData.role === 'pharmacist' ? 'Dược sĩ' : 'Bệnh nhân'}</span>
            </div>
          </div>
          <button onClick={handleLogout} className={styles.logoutBtn} title="Đăng xuất">
            <LogOut size={20} />
          </button>
        </div>
      </aside>

      {/* Main Content */}
      <main className={styles.mainContent}>
        <Outlet />
      </main>
    </div>
  );
};
