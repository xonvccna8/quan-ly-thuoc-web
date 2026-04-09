import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { AuthProvider } from './contexts/AuthContext';
import { QueryClient, QueryClientProvider } from '@tanstack/react-query';

import { AuthLayout } from './layouts/AuthLayout';
import { PrivateLayout } from './layouts/PrivateLayout';
import { Login } from './pages/auth/Login';
import { Register } from './pages/auth/Register';
import { PharmacistDashboard } from './pages/pharmacist/Dashboard';
import { MedicineList } from './pages/pharmacist/MedicineList';
import { Inventory } from './pages/pharmacist/Inventory';
import { PatientDashboard } from './pages/patient/PatientDashboard';

// Create a react-query client
const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      refetchOnWindowFocus: false,
      retry: 1,
    },
  },
});

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            {/* Public Auth Routes */}
            <Route element={<AuthLayout />}>
              <Route path="/login" element={<Login />} />
              <Route path="/register" element={<Register />} />
              <Route path="/forgot-password" element={<div>Quên mật khẩu</div>} />
            </Route>

            {/* Private Pharmacist Routes */}
            <Route element={<PrivateLayout allowedRoles={['pharmacist']} />}>
              <Route path="/pharmacist/dashboard" element={<PharmacistDashboard />} />
              <Route path="/pharmacist/medicines" element={<MedicineList />} />
              <Route path="/pharmacist/inventory" element={<Inventory />} />
              <Route path="/pharmacist/reports" element={<div>Báo cáo</div>} />
            </Route>

            {/* Private Patient Routes */}
            <Route element={<PrivateLayout allowedRoles={['patient']} />}>
              <Route path="/patient/prescriptions" element={<PatientDashboard />} />
              <Route path="/patient/profile" element={<div>Hồ sơ bệnh nhân</div>} />
            </Route>

            {/* Fallback */}
            <Route path="/" element={<Navigate to="/login" replace />} />
            <Route path="*" element={<Navigate to="/login" replace />} />
          </Routes>
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}

export default App;
