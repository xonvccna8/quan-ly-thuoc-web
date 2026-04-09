import { getDoc, doc } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { User } from '../types';

export const getUserRole = async (uid: string): Promise<User | null> => {
  try {
    const userDoc = await getDoc(doc(db, 'users', uid));
    if (userDoc.exists()) {
      return userDoc.data() as User;
    }
    return null;
  } catch (error) {
    console.error("Lỗi khi lấy thông tin user:", error);
    return null;
  }
};
