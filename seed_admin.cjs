const admin = require('firebase-admin');
const serviceAccount = require('./admin-key.json');

admin.initializeApp({
  credential: admin.credential.cert(serviceAccount)
});

const db = admin.firestore();
const auth = admin.auth();

(async () => {
  try {
    const email = "admin@tramyte.com";
    const password = "password123";
    let userRecord;
    try {
      userRecord = await auth.getUserByEmail(email);
      console.log('Tài khoản đã tồn tại:', userRecord.uid);
    } catch (e) {
      if (e.code === 'auth/user-not-found') {
        userRecord = await auth.createUser({
          email: email,
          password: password,
          displayName: 'Dược Sĩ Trưởng',
        });
        console.log('Tạo tài khoản Dược sĩ mới:', userRecord.uid);
      } else {
        throw e;
      }
    }

    // Set role in firestore
    await db.collection('users').doc(userRecord.uid).set({
      uid: userRecord.uid,
      email: email,
      role: 'pharmacist',
      displayName: 'Dược Sĩ Trưởng',
      createdAt: admin.firestore.FieldValue.serverTimestamp()
    }, { merge: true });

    // Seed dummy medicine
    await db.collection('medicines').doc('DUMMY_MED_01').set({
      name: 'Paracetamol',
      activeIngredient: 'Paracetamol 500mg',
      dosage: '500mg',
      dosageForm: 'Viên nén',
      category: 'Giảm đau, hạ sốt',
      source: 'chuong_trinh',
      quantity: 1000,
      unit: 'Viên',
      minStockLevel: 100,
      batchNumber: 'L0123',
      expiryDate: admin.firestore.Timestamp.fromDate(new Date(Date.now() + 90 * 24 * 60 * 60 * 1000)), // 90 ngày
      price: 500,
      notes: 'Thuốc mẫu hệ thống tự sinh',
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    }, { merge: true });

    console.log('✅ Khởi tạo CSDL và tài khoản Dược sĩ thành công!');
    console.log('Tên đăng nhập: ' + email);
    console.log('Mật khẩu: ' + password);
    process.exit(0);
  } catch (error) {
    console.error('Lỗi khởi tạo:', error);
    process.exit(1);
  }
})();
