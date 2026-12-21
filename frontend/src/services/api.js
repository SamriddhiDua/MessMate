import axios from 'axios';
export const api=axios.create({baseURL:import.meta.env.VITE_API_BASE_URL||'http://localhost:8081/api/v1',timeout:10000,withCredentials:true,headers:{'Content-Type':'application/json'}});
