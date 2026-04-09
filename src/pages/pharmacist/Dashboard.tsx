import React from 'react';
import { useAuth } from '../../contexts/AuthContext';
import styles from './Dashboard.module.css';

// SVG Icons cho nhẹ và không cần cài thư viện ngoài
const Icons = {
  Pill: () => (
    <svg fill="none" stroke="currentColor" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19.428 15.428a2 2 0 00-1.022-.547l-2.387-.477a6 6 0 00-3.86.517l-.318.158a6 6 0 01-3.86.517L6.05 15.21a2 2 0 00-1.806.547M8 4h8l-1 1v5.172a2 2 0 00.586 1.414l5 5c1.26 1.26.367 3.414-1.415 3.414H4.828c-1.782 0-2.674-2.154-1.414-3.414l5-5A2 2 0 009 10.172V5L8 4z" />
    </svg>
  ),
  Warning: () => (
    <svg fill="none" stroke="currentColor" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-3L13.732 4c-.77-1.333-2.694-1.333-3.464 0L3.34 16c-.77 1.333.192 3 1.732 3z" />
    </svg>
  ),
  Box: () => (
    <svg fill="none" stroke="currentColor" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
    </svg>
  ),
  Activity: () => (
    <svg fill="none" stroke="currentColor" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M9 19v-6a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2a2 2 0 002-2zm0 0V9a2 2 0 012-2h2a2 2 0 012 2v10m-6 0a2 2 0 002 2h2a2 2 0 002-2m0 0V5a2 2 0 012-2h2a2 2 0 012 2v14a2 2 0 01-2 2h-2a2 2 0 01-2-2z" />
    </svg>
  ),
  Calendar: () => (
    <svg fill="none" stroke="currentColor" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg">
      <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" />
    </svg>
  ),
};

export const PharmacistDashboard: React.FC = () => {
  const { userData } = useAuth();
  const userName = userData?.displayName || "Dược sĩ";

  return (
    <div className={styles.dashboardContainer}>
      <header className={styles.header}>
        <div className={styles.headerTitle}>
          <h1>Tổng quan Trạm Y Tế</h1>
          <p>Chào mừng <strong>{userName}</strong> quay trở lại làm việc. Chúc một ngày hiệu quả!</p>
        </div>
      </header>

      {/* Stats Cards Section */}
      <section className={styles.statsGrid}>
        <div className={styles.statCard}>
          <div className={`${styles.iconWrapper} ${styles.iconPrimary}`}>
            <Icons.Pill />
          </div>
          <div className={styles.statInfo}>
            <span className={styles.statLabel}>Tổng mã thuốc (Kho)</span>
            <span className={styles.statValue}>1,280</span>
          </div>
        </div>

        <div className={styles.statCard}>
          <div className={`${styles.iconWrapper} ${styles.iconWarning}`}>
            <Icons.Warning />
          </div>
          <div className={styles.statInfo}>
            <span className={styles.statLabel}>Sắp hết hạn (Dưới 3 tháng)</span>
            <span className={styles.statValue}>15</span>
          </div>
        </div>

        <div className={styles.statCard}>
          <div className={`${styles.iconWrapper} ${styles.iconDanger}`}>
            <Icons.Box />
          </div>
          <div className={styles.statInfo}>
            <span className={styles.statLabel}>Sắp hết hàng (Cần nhập)</span>
            <span className={styles.statValue}>8</span>
          </div>
        </div>

        <div className={styles.statCard}>
          <div className={`${styles.iconWrapper} ${styles.iconSuccess}`}>
            <Icons.Activity />
          </div>
          <div className={styles.statInfo}>
            <span className={styles.statLabel}>Luồng nhập/xuất (Hôm nay)</span>
            <span className={styles.statValue}>+42</span>
          </div>
        </div>
      </section>

      {/* Main Content Info Panels */}
      <section className={styles.contentGrid}>
        {/* Left Panel: Analytics or Big Table Placeholder */}
        <div className={styles.panel}>
          <div className={styles.panelHeader}>
            <h2>
              <Icons.Activity /> 
              Biểu đồ xuất/nhập thuốc trong tuần
            </h2>
          </div>
          <div className={styles.emptyState}>
            <Icons.Calendar />
            <h3>Đang thu thập dữ liệu</h3>
            <p>Biểu đồ sẽ tự động hiển thị sau khi ghi nhận giao dịch nhập/xuất thuốc đầu tiên trong tuần này.</p>
          </div>
        </div>

        {/* Right Panel: Recent Activities or Alerts */}
        <div className={styles.panel}>
          <div className={styles.panelHeader}>
            <h2>Hoạt động gần đây</h2>
          </div>
          <ul className={styles.recentList}>
            <li className={styles.recentItem}>
              <div className={styles.recentIcon}><Icons.Pill /></div>
              <div className={styles.recentDetails}>
                <p>Xuất kho <strong>Paracetamol 500mg</strong></p>
                <span>5 phút trước • Bệnh nhân: Trần Văn T.</span>
              </div>
            </li>
            <li className={styles.recentItem}>
              <div className={styles.recentIcon}><Icons.Box /></div>
              <div className={styles.recentDetails}>
                <p>Nhập kho <strong>Thuốc ho Bổ Phế</strong></p>
                <span>2 tiếng trước • Số lượng: 50 hộp</span>
              </div>
            </li>
            <li className={styles.recentItem}>
              <div className={styles.recentIcon}><Icons.Warning /></div>
              <div className={styles.recentDetails}>
                <p>Cảnh báo: <strong>Amoxicillin</strong> sắp hết</p>
                <span>Hôm qua • Tồn kho: 3 vỉ</span>
              </div>
            </li>
          </ul>
        </div>
      </section>
    </div>
  );
};
