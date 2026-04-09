import React, { useState, useEffect } from 'react';
import * as XLSX from 'xlsx';
import { Upload, FileDown, PlusCircle, History } from 'lucide-react';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../components/ui/Table';
import { useAuth } from '../../contexts/AuthContext';
import { useMedicines } from '../../hooks/useMedicines';
import { medicineService } from '../../services/medicineService';
import { transactionService } from '../../services/transactionService';
import { patientService } from '../../services/patientService';
import { userService } from '../../services/userService';
import styles from './Inventory.module.css';
import { format } from 'date-fns';
import type { StockTransaction, Medicine, User } from '../../types';

export const Inventory: React.FC = () => {
  const { userData } = useAuth();
  const { data: medicines } = useMedicines();
  const [isProcessing, setIsProcessing] = useState(false);
  const [transactions, setTransactions] = useState<StockTransaction[]>([]);
  const [patients, setPatients] = useState<User[]>([]);

  // Modal control states
  const [showModal, setShowModal] = useState(false);
  const [formData, setFormData] = useState({
    medicineId: '',
    type: 'import' as 'import' | 'export',
    quantity: '',
    reason: '',
    patientId: ''
  });

  useEffect(() => {
    loadTransactions();
    userService.getPatients().then(setPatients);
  }, []);

  const loadTransactions = async () => {
    try {
      const data = await transactionService.getRecentTransactions();
      setTransactions(data);
    } catch(e) {
      console.error(e);
    }
  };

  const handleFileUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;

    setIsProcessing(true);
    try {
      const data = await file.arrayBuffer();
      const workbook = XLSX.read(data, { type: 'array' });
      const firstSheetName = workbook.SheetNames[0];
      const worksheet = workbook.Sheets[firstSheetName];
      const jsonData = XLSX.utils.sheet_to_json(worksheet, { header: 1 }) as any[][];

      // Bỏ qua dòng tiêu đề (jsonData[0])
      const rows = jsonData.slice(1).filter(row => row.length > 0 && row[0]); // Đảm bảo dòng có dữ liệu và có Tên

      let importedCount = 0;
      for (const row of rows) {
        // Cấu trúc dự kiến theo File APPYTE cũ:
        // [0] Tên | [1] Hoạt chất | [2] Hàm lượng | [3] Quy cách | [4] Danh mục | [5] Số lượng | [6] Đơn vị | [7] HSD | [8] Số lô
        const name = row[0]?.toString() || '';
        const qty = Number(row[5]) || 0;
        
        if (!name) continue;

        const newMed: Omit<Medicine, 'id'> = {
          name: name,
          activeIngredient: row[1]?.toString() || 'Chưa rõ',
          dosage: row[2]?.toString() || '-',
          dosageForm: row[3]?.toString() || 'Viên',
          category: row[4]?.toString() || 'Khác',
          source: 'khac', // Mặc định
          quantity: 0, // Khởi tạo 0 để Transaction tự động cộng dồn
          unit: row[6]?.toString() || 'Viên',
          minStockLevel: 10,
          batchNumber: row[8]?.toString() || 'L01',
          expiryDate: new Date(), // Trong thực tế cần parse string
        };

        // Ghi vào Medicine table
        const medId = await medicineService.create(newMed);

        // Ghi transaction nhập kho đồng bộ thẳng lên Firebase
        if (qty > 0) {
          await transactionService.processTransaction(
            medId,
            'import',
            qty,
            userData?.displayName || 'Dược sĩ (System)',
            'Nhập kho hàng loạt từ Excel gốc'
          );
        }

        importedCount++;
      }

      alert(`Đã nhập thành công ${importedCount} loại thuốc từ file Excel!`);
      // Reload page list
      window.location.reload();
    } catch (error) {
      console.error(error);
      alert("Lỗi khi đọc file Excel. Định dạng không hợp lệ.");
    } finally {
      setIsProcessing(false);
      // Reset input
      e.target.value = '';
    }
  };

  const handleDownloadTemplate = () => {
    const ws = XLSX.utils.aoa_to_sheet([
      ["Tên Thuốc (*)", "Hoạt chất", "Hàm lượng", "Dạng bào chế", "Danh mục", "Số lượng nhập (*)", "Đơn vị tính (*)", "Hạn sử dụng", "Số lô"],
      ["Paracetamol", "Paracetamol 500", "500mg", "Viên nén", "Giảm đau", 100, "Viên", "20/12/2026", "L26"]
    ]);
    const wb = XLSX.utils.book_new();
    XLSX.utils.book_append_sheet(wb, ws, "DanhSachThuoc");
    XLSX.writeFile(wb, "Template_NhapKho_Appyte.xlsx");
  };

  const handleManualSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!formData.medicineId || !formData.quantity || isNaN(Number(formData.quantity))) {
      alert("Vui lòng điền đủ thuốc và số lượng hợp lệ.");
      return;
    }

    try {
      await transactionService.processTransaction(
        formData.medicineId,
        formData.type,
        Number(formData.quantity),
        userData?.displayName || 'Dược sĩ',
        formData.reason || (formData.type === 'import' ? 'Nhập bổ sung thủ công' : 'Xuất kho sử dụng')
      );

      // Create electronic prescription if exported to a patient
      if (formData.type === 'export' && formData.patientId) {
        const selectedMed = medicines?.find(m => m.id === formData.medicineId);
        await patientService.createPrescription({
          patientId: formData.patientId,
          prescribedDate: new Date(),
          items: [{
            medicineId: formData.medicineId,
            name: selectedMed?.name || 'Tên thuốc chưa rõ',
            quantity: Number(formData.quantity),
            instructions: formData.reason || 'Sử dụng theo chỉ định y tế'
          }],
          notes: 'Được cấp phát trực tiếp từ Kho',
          status: 'active'
        });
      }
      
      alert(`Đã ${formData.type === 'import' ? 'NHẬP' : 'XUẤT'} kho thành công!`);
      setShowModal(false);
      setFormData({ medicineId: '', type: 'import', quantity: '', reason: '', patientId: '' });
      loadTransactions();
    } catch (err: any) {
      alert(`Thất bại: ${err.message}`);
    }
  };

  return (
    <div className={styles.container}>
      <header className={styles.header}>
        <div>
          <h1 className={styles.title}>Quản lý Nhập Xuất</h1>
          <p className={styles.subtitle}>Điều hướng toàn bộ biến động kho và nhập hàng loạt qua Excel</p>
        </div>
      </header>

      <div className={styles.actionGrid}>
        <div className={styles.actionCard}>
          <Upload size={36} className={styles.actionIcon} />
          <h3 className={styles.actionTitle}>
            {isProcessing ? "Đang xử lý dữ liệu..." : "Nhập kho Excel"}
          </h3>
          <p className={styles.actionDesc}>Chọn hoặc kéo thả file .xlsx để tải hàng loạt danh mục thuốc mới.</p>
          {!isProcessing && (
            <input 
              type="file" 
              accept=".xlsx,.xls" 
              className={styles.fileInput} 
              onChange={handleFileUpload} 
            />
          )}
        </div>

        <div className={styles.actionCard} onClick={handleDownloadTemplate}>
          <FileDown size={36} className={styles.actionIcon} />
          <h3 className={styles.actionTitle}>Tải File Mẫu (Template)</h3>
          <p className={styles.actionDesc}>Tải biểu mẫu hệ thống tiêu chuẩn để điền thuốc trước khi upload lên nền tảng.</p>
        </div>

        <div className={styles.actionCard} onClick={() => setShowModal(true)}>
          <PlusCircle size={36} className={styles.actionIcon} />
          <h3 className={styles.actionTitle}>Nhập / Xuất thủ công</h3>
          <p className={styles.actionDesc}>Điều chỉnh số lượng một cách thủ công thông qua biểu mẫu quét đơn vị.</p>
        </div>
      </div>

      <div className={styles.historySection}>
        <div className={styles.historyHeader}>
          <div style={{ display: 'flex', alignItems: 'center', gap: '0.5rem' }}>
            <History size={20} /> Lịch sử giao dịch gần đây
          </div>
        </div>
        
        {transactions.length === 0 ? (
          <div className={styles.emptyState}>Chưa có giao dịch biến động kho nào hệ được ghi nhận.</div>
        ) : (
          <Table>
            <Thead>
              <Tr>
                <Th>Ngày Giao Dịch</Th>
                <Th>Loại</Th>
                <Th>Mã Thuốc (ID)</Th>
                <Th>Số lượng</Th>
                <Th>Tồn đầu - Tồn cuối</Th>
                <Th>Người thực hiện</Th>
              </Tr>
            </Thead>
            <Tbody>
              {transactions.map(t => (
                <Tr key={t.id}>
                  <Td>{t.date?.toDate ? format(t.date.toDate(), 'dd/MM/yyyy HH:mm') : 'N/A'}</Td>
                  <Td>
                    <span className={`${styles.typeBadge} ${t.type === 'import' ? styles.importType : styles.exportType}`}>
                      {t.type === 'import' ? 'NHẬP KHO' : 'XUẤT KHO'}
                    </span>
                  </Td>
                  <Td><code>{t.medicineId.substring(0,8)}...</code></Td>
                  <Td><b>{t.type === 'import' ? '+' : '-'}{t.quantityDelta}</b></Td>
                  <Td>{t.previousQty} ➔ {t.newQty}</Td>
                  <Td>{t.performedBy}</Td>
                </Tr>
              ))}
            </Tbody>
          </Table>
        )}
      </div>

      {showModal && (
        <div className={styles.modalOverlay}>
          <div className={styles.modalContent}>
            <div className={styles.modalHeader}>
              <h2>Biểu mẫu Giao dịch Thủ công</h2>
              <button className={styles.closeBtn} onClick={() => setShowModal(false)}>&times;</button>
            </div>
            <form onSubmit={handleManualSubmit}>
              <div className={styles.modalBody}>
                <div className={styles.formGroup}>
                  <label>Loại Giao dịch</label>
                  <select 
                    className={styles.select} 
                    value={formData.type} 
                    onChange={e => setFormData({...formData, type: e.target.value as any})}
                  >
                    <option value="import">Nhập kho (+ Thêm thuộc)</option>
                    <option value="export">Xuất kho (- Rút thuốc ra)</option>
                  </select>
                </div>
                <div className={styles.formGroup}>
                  <label>Chọn tên thuốc (*)</label>
                  <select 
                    className={styles.select} 
                    required 
                    value={formData.medicineId}
                    onChange={e => setFormData({...formData, medicineId: e.target.value})}
                  >
                    <option value="">-- Chọn thuốc trong hệ thống --</option>
                    {(medicines || []).map(med => (
                      <option key={med.id} value={med.id}>{med.name} (Tồn hiện tại: {med.quantity})</option>
                    ))}
                  </select>
                </div>
                
                {formData.type === 'export' && (
                  <div className={styles.formGroup}>
                    <label>Người nhận (Bệnh nhân điện tử)</label>
                    <select 
                      className={styles.select} 
                      value={formData.patientId}
                      onChange={e => setFormData({...formData, patientId: e.target.value})}
                    >
                      <option value="">-- Cấp phát tự do (Không lưu hồ sơ) --</option>
                      {patients.map(p => (
                        <option key={p.uid} value={p.uid}>{p.displayName} ({p.email})</option>
                      ))}
                    </select>
                  </div>
                )}

                <div className={styles.formGroup}>
                  <label>Số lượng (*)</label>
                  <input 
                    type="number" 
                    min="1"
                    className={styles.input} 
                    required 
                    value={formData.quantity}
                    onChange={e => setFormData({...formData, quantity: e.target.value})}
                    placeholder="VD: 100"
                  />
                </div>
                <div className={styles.formGroup}>
                  <label>Lý do / Phụ chú</label>
                  <textarea 
                    className={styles.textarea} 
                    rows={2}
                    value={formData.reason}
                    onChange={e => setFormData({...formData, reason: e.target.value})}
                    placeholder="Ghi chú thêm nếu cần..."
                  />
                </div>
              </div>
              <div className={styles.modalFooter}>
                <button type="button" className={styles.btnCancel} onClick={() => setShowModal(false)}>Hủy bỏ</button>
                <button type="submit" className={styles.btnSubmit}>Xác nhận Giao dịch</button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
