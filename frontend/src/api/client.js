import axios from 'axios';

const client = axios.create({
  baseURL: '/api',
  timeout: 15000
});

client.interceptors.response.use(
  (r) => r,
  (err) => {
    const msg =
      err.response?.data?.message ||
      err.message ||
      '请求失败';
    return Promise.reject(new Error(msg));
  }
);

export async function fetchSummary(params) {
  const { data } = await client.get('/summary', { params });
  return data;
}

export async function fetchCategories() {
  const { data } = await client.get('/categories');
  return data;
}

export async function createCategory(body) {
  const { data } = await client.post('/categories', body);
  return data;
}

export async function deleteCategory(id) {
  await client.delete(`/categories/${encodeURIComponent(id)}`);
}

export async function fetchTransactions(params) {
  const { data } = await client.get('/transactions', { params });
  return data;
}

export async function createTransaction(body) {
  const { data } = await client.post('/transactions', body);
  return data;
}

export async function updateTransaction(id, body) {
  const { data } = await client.put(`/transactions/${id}`, body);
  return data;
}

export async function deleteTransaction(id) {
  await client.delete(`/transactions/${id}`);
}
