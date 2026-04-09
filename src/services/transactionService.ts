import { collection, doc, runTransaction, Timestamp, query, orderBy, getDocs } from 'firebase/firestore';
import { db } from '../config/firebase';
import type { StockTransaction, TransactionType } from '../types';

export const transactionService = {
  /**
   * Tạo giao dịch XUẤT/NHẬP kho sử dụng Firestore Transaction để tránh race-condition tồn âm.
   */
  async processTransaction(
    medicineId: string, 
    type: TransactionType, 
    quantityDelta: number, 
    performedBy: string,
    reason: string
  ): Promise<void> {
    const medicineRef = doc(db, 'medicines', medicineId);
    const transactionRef = doc(collection(db, 'stockTransactions'));

    await runTransaction(db, async (transaction) => {
      // 1. Đọc số lượng tồn kho hiện hành
      const sfDoc = await transaction.get(medicineRef);
      if (!sfDoc.exists()) {
        throw new Error("Thuốc không tồn tại trong kho!");
      }

      const currentQty = sfDoc.data().quantity;

      // 2. Tính toán số lượng mới
      let newQty = currentQty;
      if (type === 'import') {
        newQty += quantityDelta;
      } else if (type === 'export') {
        newQty -= quantityDelta;
        // Kiểm tra tồn kho âm
        if (newQty < 0) {
          throw new Error(`Cảnh báo xuất quá số lượng. Tồn kho hiện tại: ${currentQty}`);
        }
      }

      // 3. Thực hiện ghi: cập nhật Medicine
      transaction.update(medicineRef, {
        quantity: newQty,
        updatedAt: Timestamp.now()
      });

      // 4. Thực hiện ghi: Log giao dịch
      const txData: StockTransaction = {
        type,
        medicineId,
        quantityDelta,
        previousQty: currentQty,
        newQty,
        date: Timestamp.now(),
        performedBy,
        reason
      };
      
      transaction.set(transactionRef, txData);
    });
  },

  async getRecentTransactions(): Promise<StockTransaction[]> {
    const q = query(collection(db, 'stockTransactions'), orderBy('date', 'desc'));
    const snapshot = await getDocs(q);
    return snapshot.docs.map(d => ({ id: d.id, ...d.data() } as StockTransaction));
  }
};
