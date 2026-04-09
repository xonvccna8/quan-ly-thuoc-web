import React, { useState } from 'react';
import { useMedicines } from '../../hooks/useMedicines';
import { Table, Thead, Tbody, Tr, Th, Td } from '../../components/ui/Table';
import { Badge } from '../../components/ui/Badge';
import { Button } from '../../components/ui/Button';
import { Input } from '../../components/ui/Input';
import { checkExpiryStatus, getStatusBadgeVariant, getStatusText } from '../../utils/expiryLogic';
import { Plus, Search, Filter } from 'lucide-react';
import styles from './MedicineList.module.css';
import { format } from 'date-fns';

export const MedicineList: React.FC = () => {
  const { data: medicines, isLoading, error } = useMedicines();
  const [searchTerm, setSearchTerm] = useState('');

  if (isLoading) return <div className={styles.loading}>Đang tải danh sách thuốc...</div>;
  if (error) return <div className={styles.error}>Lỗi khi tải dữ liệu.</div>;

  const filteredMedicines = (medicines || []).filter(med => 
    med.name.toLowerCase().includes(searchTerm.toLowerCase()) ||
    med.activeIngredient.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className={styles.container}>
      <header className={styles.header}>
        <div>
          <h1 className={styles.title}>Quản lý Kho Thuốc</h1>
          <p className={styles.subtitle}>Xem và quản lý tất cả các loại thuốc trong trạm y tế</p>
        </div>
        <Button className={styles.addBtn}>
          <Plus size={18} /> Thêm Thuốc Mới
        </Button>
      </header>

      <div className={styles.filters}>
        <div className={styles.searchBox}>
          <Search className={styles.searchIcon} size={18} />
          <Input 
            placeholder="Tìm theo tên hoặc hoạt chất..." 
            value={searchTerm}
            onChange={(e) => setSearchTerm(e.target.value)}
            className={styles.searchInput}
          />
        </div>
        <Button variant="outline"><Filter size={18} /> Lọc</Button>
      </div>

      <Table>
        <Thead>
          <Tr>
            <Th>Tên Thuốc & Hoạt chất</Th>
            <Th>Bào chế & Hàm lượng</Th>
            <Th>Tồn kho</Th>
            <Th>Hạn dùng</Th>
            <Th>Nguồn</Th>
            <Th>Trạng thái</Th>
            <Th>Thao tác</Th>
          </Tr>
        </Thead>
        <Tbody>
          {filteredMedicines.map(med => {
            const expStatus = checkExpiryStatus(med.expiryDate?.toDate ? med.expiryDate.toDate() : new Date());
            const isLowStock = med.quantity <= med.minStockLevel;

            return (
              <Tr key={med.id}>
                <Td>
                  <div className={styles.medName}>{med.name}</div>
                  <div className={styles.medDetails}>{med.activeIngredient}</div>
                </Td>
                <Td>
                  <div>{med.dosageForm}</div>
                  <div className={styles.medDetails}>{med.dosage}</div>
                </Td>
                <Td>
                  <span className={isLowStock ? styles.textDanger : ''}>
                    {med.quantity} {med.unit}
                  </span>
                </Td>
                <Td>
                  {med.expiryDate?.toDate ? format(med.expiryDate.toDate(), 'dd/MM/yyyy') : 'N/A'}
                </Td>
                <Td>{med.source}</Td>
                <Td>
                  <div className={styles.badges}>
                    <Badge variant={getStatusBadgeVariant(expStatus)}>
                      {getStatusText(expStatus)}
                    </Badge>
                    {isLowStock && <Badge variant="warning">Sắp hết</Badge>}
                  </div>
                </Td>
                <Td>
                  <Button variant="ghost" size="sm">Sửa</Button>
                </Td>
              </Tr>
            );
          })}
          {filteredMedicines.length === 0 && (
            <Tr>
              <Td colSpan={7} style={{ textAlign: 'center', padding: '2rem' }}>
                Không tìm thấy thuốc nào.
              </Td>
            </Tr>
          )}
        </Tbody>
      </Table>
    </div>
  );
};
