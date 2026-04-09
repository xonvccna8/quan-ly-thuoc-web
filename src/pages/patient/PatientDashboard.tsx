import React, { useEffect, useState } from 'react';
import { useAuth } from '../../contexts/AuthContext';
import { patientService } from '../../services/patientService';
import type { Prescription } from '../../types';
import { format } from 'date-fns';
import styles from './PatientDashboard.module.css';

// Lightweight Icons 
const Icons = {
  Heart: () => <svg fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" d="M4.318 6.318a4.5 4.5 0 000 6.364L12 20.364l7.682-7.682a4.5 4.5 0 00-6.364-6.364L12 7.636l-1.318-1.318a4.5 4.5 0 00-6.364 0z"/></svg>,
  Pill: () => <svg fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" d="M19.428 15.428a2 2 0 00-1.022-.547l-2.387-.477a6 6 0 00-3.86.517l-.318.158a6 6 0 01-3.86.517L6.05 15.21a2 2 0 00-1.806.547M8 4h8l-1 1v5.172a2 2 0 00.586 1.414l5 5c1.26 1.26.367 3.414-1.415 3.414H4.828c-1.782 0-2.674-2.154-1.414-3.414l5-5A2 2 0 009 10.172V5L8 4z" /></svg>,
  Calendar: () => <svg fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" d="M8 7V3m8 4V3m-9 8h10M5 21h14a2 2 0 002-2V7a2 2 0 00-2-2H5a2 2 0 00-2 2v12a2 2 0 002 2z" /></svg>,
  CheckCircle: () => <svg fill="none" stroke="currentColor" strokeWidth={2} viewBox="0 0 24 24"><path strokeLinecap="round" strokeLinejoin="round" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" /></svg>,
};

export const PatientDashboard: React.FC = () => {
  const { userData, currentUser } = useAuth();
  const [prescriptions, setPrescriptions] = useState<Prescription[]>([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (currentUser?.uid) {
      patientService.getMyPrescriptions(currentUser.uid)
        .then(setPrescriptions)
        .finally(() => setLoading(false));
    }
  }, [currentUser]);

  return (
    <div className={styles.container}>
      <header className={styles.header}>
        <div className={styles.patientInfo}>
          <div className={styles.avatarWrap}>
            <Icons.Heart />
          </div>
          <div>
            <h1 className={styles.title}>Hồ Sơ Y Tế Cá Nhân</h1>
            <p className={styles.subtitle}>Bệnh nhân: <strong>{userData?.displayName}</strong></p>
          </div>
        </div>
      </header>

      <section className={styles.mainContent}>
        <h2 className={styles.sectionTitle}>Đơn thuốc đang điều trị</h2>
        
        {loading ? (
          <div className={styles.emptyState}>Đang tải dữ liệu hồ sơ...</div>
        ) : prescriptions.length === 0 ? (
          <div className={styles.emptyState}>
            <div className={styles.emptyIcon}><Icons.CheckCircle /></div>
            <h3>Sức khỏe của bạn rất tốt!</h3>
            <p>Tuyệt vời! Hiện tại bạn không có đơn thuốc hay liệu trình nào đang phải theo dõi.</p>
          </div>
        ) : (
          <div className={styles.prescriptionGrid}>
            {prescriptions.map(p => {
              const dateStr = p.prescribedDate?.toDate ? format(p.prescribedDate.toDate(), 'dd/MM/yyyy HH:mm') : 'Mới nhất';
              return (
                <div key={p.id} className={styles.prescriptionCard}>
                  <div className={styles.cardHeader}>
                    <div className={styles.cardBadge}>
                      Đơn thuốc mới
                    </div>
                    <div className={styles.dateLabel}>
                      <span className={styles.iconS}><Icons.Calendar /></span>
                      {dateStr}
                    </div>
                  </div>
                  
                  <div className={styles.cardBody}>
                    <ul className={styles.medList}>
                      {p.items.map((item, idx) => (
                        <li key={idx} className={styles.medItem}>
                          <div className={styles.medIcon}><Icons.Pill /></div>
                          <div className={styles.medDetail}>
                            <h4>{item.name}</h4>
                            <span className={styles.medInstructions}>
                              Số lượng: {item.quantity} | {item.instructions}
                            </span>
                          </div>
                        </li>
                      ))}
                    </ul>
                  </div>

                  {p.notes && (
                    <div className={styles.cardNotes}>
                      Lời dặn của dược sĩ: <em>"{p.notes}"</em>
                    </div>
                  )}
                  
                  <div className={styles.cardFooter}>
                    <button className={styles.feedbackBtn}>
                      Gửi báo cáo tác dụng phụ
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
};
