import { createSlice } from '@reduxjs/toolkit'

const initialState = {
  isAuthenticated: localStorage.getItem('auth') === 'true',
  role: localStorage.getItem('role') || null,
  patientId: localStorage.getItem('patientId') || null,
  userId: localStorage.getItem('userId') || null,
  token: localStorage.getItem('token') || null,
}

const authSlice = createSlice({
  name: 'auth',
  initialState,
  reducers: {
    loginSuccess: (state, action) => {
      const { role, patientId, userId, token } = action.payload;
      state.isAuthenticated = true;
      state.role = role;
      state.patientId = patientId || null;
      state.userId = userId || null;
      state.token = token || null;
      localStorage.setItem('auth', 'true');
      localStorage.setItem('role', role);
      if (patientId) {
        localStorage.setItem('patientId', patientId);
      } else {
        localStorage.removeItem('patientId');
      }
      if (userId) {
        localStorage.setItem('userId', userId);
      } else {
        localStorage.removeItem('userId');
      }
      if (token) {
        localStorage.setItem('token', token);
      } else {
        localStorage.removeItem('token');
      }
    },
    logout: (state) => {
      state.isAuthenticated = false;
      state.role = null;
      state.patientId = null;
      state.userId = null;
      state.token = null;
      localStorage.removeItem('auth');
      localStorage.removeItem('role');
      localStorage.removeItem('patientId');
      localStorage.removeItem('userId');
      localStorage.removeItem('token');
      localStorage.removeItem('cases');
      localStorage.removeItem('stats');
      localStorage.removeItem('geminiEnabled');
      localStorage.removeItem('reviewQueue');
    },
  },
})

export const { loginSuccess, logout } = authSlice.actions
export default authSlice.reducer
