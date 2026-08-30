export const services = [
  { id: 1, name: '基础洗护', category: '日常护理', duration: '60 分钟', price: 98, color: '#8bbf9f', description: '温和洗浴、吹干、基础梳理与耳部清洁。', popular: true },
  { id: 2, name: '精致造型', category: '美容造型', duration: '90 分钟', price: 168, color: '#e6a45c', description: '根据毛发状态定制修剪，打造清爽精致造型。', popular: true },
  { id: 3, name: '贵宾专享', category: '品种护理', duration: '120 分钟', price: 268, color: '#8a9cc3', description: '贵宾、比熊等长毛犬种的专业造型护理。', popular: false },
  { id: 4, name: '猫咪安心洗护', category: '猫咪护理', duration: '75 分钟', price: 138, color: '#d18d91', description: '低应激环境下完成洗护、剪甲和毛发护理。', popular: true }
]

export const stores = [
  { id: 1, name: '滨江旗舰店', address: '滨江区江南大道 188 号', distance: '1.2 km', rating: 4.9, slots: '今日余 6' },
  { id: 2, name: '城西生活馆', address: '西湖区文三路 68 号', distance: '3.8 km', rating: 4.8, slots: '今日余 3' },
  { id: 3, name: '东站宠物空间', address: '上城区新塘路 555 号', distance: '5.1 km', rating: 4.7, slots: '明日可约' }
]

export const appointments = [
  { id: 'PA-20260831-001', pet: '豆豆', type: '精致造型', store: '滨江旗舰店', date: '2026-08-31', time: '14:30', status: 'confirmed', price: 168 },
  { id: 'PA-20260906-014', pet: '年糕', type: '猫咪安心洗护', store: '城西生活馆', date: '2026-09-06', time: '10:00', status: 'pending', price: 138 },
  { id: 'PA-20260810-088', pet: '豆豆', type: '基础洗护', store: '滨江旗舰店', date: '2026-08-10', time: '16:00', status: 'completed', price: 98 }
]

export const pets = [
  { id: 1, name: '豆豆', type: '狗狗', breed: '比熊', age: '3 岁', weight: '6.8 kg', note: '怕吹风机高档，喜欢鸡肉冻干', avatar: '🐶' },
  { id: 2, name: '年糕', type: '猫咪', breed: '英短', age: '2 岁', weight: '4.2 kg', note: '需要准备安抚喷雾', avatar: '🐱' }
]

export const adminStats = {
  revenue: [6800, 7200, 8100, 7650, 9240, 10120, 11860],
  bookings: [42, 48, 52, 47, 61, 68, 74],
  distribution: [
    { value: 38, name: '基础洗护' },
    { value: 29, name: '精致造型' },
    { value: 18, name: '猫咪洗护' },
    { value: 15, name: '贵宾专享' }
  ]
}
