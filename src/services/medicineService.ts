import { collection, doc, getDocs, getDoc, setDoc, deleteDoc, updateDoc, Timestamp, query, orderBy } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { Medicine } from '../types';

const collectionName = 'medicines';

export const medicineService = {
  async getAll(): Promise<Medicine[]> {
    const q = query(collection(db, collectionName), orderBy('name', 'asc'));
    const snapshot = await getDocs(q);
    return snapshot.docs.map(doc => ({ id: doc.id, ...doc.data() } as Medicine));
  },

  async getById(id: string): Promise<Medicine | null> {
    const docRef = doc(db, collectionName, id);
    const snapshot = await getDoc(docRef);
    if (snapshot.exists()) {
      return { id: snapshot.id, ...snapshot.data() } as Medicine;
    }
    return null;
  },

  async create(data: Omit<Medicine, 'id'>): Promise<string> {
    const newDocRef = doc(collection(db, collectionName));
    const now = Timestamp.now();
    await setDoc(newDocRef, {
      ...data,
      createdAt: now,
      updatedAt: now,
    });
    return newDocRef.id;
  },

  async update(id: string, data: Partial<Medicine>): Promise<void> {
    const docRef = doc(db, collectionName, id);
    await updateDoc(docRef, {
      ...data,
      updatedAt: Timestamp.now(),
    });
  },

  async delete(id: string): Promise<void> {
    const docRef = doc(db, collectionName, id);
    await deleteDoc(docRef);
  }
};
