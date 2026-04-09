import { differenceInDays } from 'date-fns';

export type ExpiryStatus = 'safe' | 'warning' | 'expired';

export const checkExpiryStatus = (expiryDate: Date | number | string): ExpiryStatus => {
  const diff = differenceInDays(new Date(expiryDate), new Date());
  if (diff < 0) return 'expired';
  if (diff <= 90) return 'warning'; // Cảnh báo trước 3 tháng (90 ngày) cho thuốc
  return 'safe';
};

export const getStatusBadgeVariant = (status: ExpiryStatus) => {
  switch (status) {
    case 'expired': return 'danger';
    case 'warning': return 'warning';
    case 'safe': return 'success';
    default: return 'default';
  }
};

export const getStatusText = (status: ExpiryStatus) => {
  switch (status) {
    case 'expired': return 'Hết hạn';
    case 'warning': return 'Sắp hết hạn';
    case 'safe': return 'An toàn';
    default: return 'Không rõ';
  }
};
