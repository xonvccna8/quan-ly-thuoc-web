export type Role = 'pharmacist' | 'patient';

export interface User {
  uid: string;
  email: string;
  role: Role;
  displayName: string;
  phone?: string;
  createdAt?: string | Date | any;
}

export type MedicineSource = 'chuong_trinh' | 'vien_tro' | 'mua_ngoai' | 'khac';

export interface Medicine {
  id?: string;
  name: string;
  activeIngredient: string; // Hoạt chất
  dosage: string; // Hàm lượng
  dosageForm: string; // Dạng bào chế
  category: string; // Nhóm thuốc
  source: MedicineSource; // Nguồn thuốc
  quantity: number; // Tổng số lượng tồn
  unit: string; // Đơn vị tính
  minStockLevel: number; // Tồn kho tối thiểu báo động
  batchNumber: string; // Số lô
  expiryDate: string | Date | any; // Hạn sử dụng (Timestamp)
  price?: number; // Đơn giá
  notes?: string; 
  imageUrl?: string;
  createdAt?: string | Date | any;
  updatedAt?: string | Date | any;
}

export type TransactionType = 'import' | 'export';

export interface StockTransaction {
  id?: string;
  type: TransactionType;
  medicineId: string;
  quantityDelta: number; // Số lượng thay đổi (dương)
  previousQty: number; // Tồn đầu
  newQty: number; // Tồn cuối
  date: string | Date | any; // Ngày thực hiện
  performedBy: string; // ID dược sĩ
  reason?: string; 
}

export interface PrescriptionItem {
  medicineId: string;
  name: string;
  quantity: number;
  instructions: string;
}

export interface Prescription {
  id?: string;
  patientId: string;
  prescribedDate: string | Date | any;
  items: PrescriptionItem[];
  notes?: string;
  status: 'active' | 'completed';
}

export interface PatientFeedback {
  id?: string;
  patientId: string;
  prescriptionId: string;
  status: 'recovering' | 'not_improving' | 'side_effects';
  notes: string;
  date: string | Date | any;
}

export interface AppNotification {
  id?: string;
  userId: string;
  title: string;
  message: string;
  type: 'expiry_warning' | 'low_stock' | 'system';
  read: boolean;
  createdAt: string | Date | any;
}
