import { collection, query, where, getDocs, addDoc, serverTimestamp, orderBy } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { Prescription } from '../types';

export const patientService = {
  async createPrescription(data: Omit<Prescription, 'id'>): Promise<string> {
    try {
      const docRef = await addDoc(collection(db, 'prescriptions'), {
        ...data,
        prescribedDate: serverTimestamp()
      });
      return docRef.id;
    } catch (error) {
      console.error("Lỗi tạo đơn thuốc:", error);
      throw error;
    }
  },

  async getMyPrescriptions(patientId: string): Promise<Prescription[]> {
    try {
      const q = query(
        collection(db, 'prescriptions'), 
        where('patientId', '==', patientId),
        orderBy('prescribedDate', 'desc')
      );
      const snapshot = await getDocs(q);
      const list: Prescription[] = [];
      snapshot.forEach(doc => {
        list.push({ id: doc.id, ...doc.data() } as Prescription);
      });
      return list;
    } catch (error) {
      console.error("Lỗi lấy đơn thuốc:", error);
      // Fallback due to missing index: query without orderBy if it fails
      if(error instanceof Error && error.message.includes('index')){
        const rawQ = query(collection(db, 'prescriptions'), where('patientId', '==', patientId));
        const rawSnap = await getDocs(rawQ);
        const list: Prescription[] = [];
        rawSnap.forEach(doc => {
          list.push({ id: doc.id, ...doc.data() } as Prescription);
        });
        // manual sort
        return list.sort((a,b) => {
          const tA = (a.prescribedDate as any)?.toMillis ? (a.prescribedDate as any).toMillis() : 0;
          const tB = (b.prescribedDate as any)?.toMillis ? (b.prescribedDate as any).toMillis() : 0;
          return tB - tA;
        });
      }
      return [];
    }
  }
};
