import { collection, query, where, getDocs } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { User } from '../types';

export const userService = {
  async getPatients(): Promise<User[]> {
    try {
      const q = query(collection(db, 'users'), where('role', '==', 'patient'));
      const snapshot = await getDocs(q);
      const patients: User[] = [];
      snapshot.forEach(doc => {
        patients.push({ uid: doc.id, ...doc.data() } as User);
      });
      return patients;
    } catch (error) {
      console.error("Lỗi lấy danh sách bệnh nhân:", error);
      return [];
    }
  }
};
