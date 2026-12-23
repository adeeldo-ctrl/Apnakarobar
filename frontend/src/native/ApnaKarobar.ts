import {NativeModules, Platform} from 'react-native';

export type Shop = {
  id: number;
  name: string;
  owner: string;
  phone: string;
  latitude: number;
  longitude: number;
  notes: string;
  totalSales: number;
  totalPaid: number;
  photoPath?: string | null;
  category: string;
};

export type ShopDraft = Pick<Shop, 'name' | 'owner' | 'phone' | 'latitude' | 'longitude' | 'notes'> & {photoPath?: string | null; category: string};

export type ShopTransaction = { id: number; shopId: number; type: string; amount: number; quantity: number; unitPrice: number; note: string; createdAt: number; };

export type Product = {
  id: number;
  name: string;
  sku: string;
  unit: string;
  purchasePrice: number;
  salePrice: number;
  stockQuantity: number;
  lowStockLevel: number;
  createdAt: number;
  isLowStock: boolean;
};

export type ProductDraft = Omit<Product, 'isLowStock'>;


type ApnaKarobarNativeModule = {
  getShops(): Promise<Shop[]>;
  saveShop(shop: ShopDraft): Promise<number>;
  updateShop(shop: Shop): Promise<void>;
  deleteShop(shopId: number): Promise<void>;
  getShopTransactions(shopId: number): Promise<ShopTransaction[]>;
  addShopSale(shopId: number, amount: number, quantity: number, unitPrice: number, note: string): Promise<void>;
  addShopPayment(shopId: number, amount: number, note: string): Promise<void>;
  getProducts(): Promise<Product[]>;
  saveProduct(product: ProductDraft): Promise<number>;
  adjustStock(productId: number, quantity: number, type: 'IN' | 'OUT', note: string): Promise<void>;
  getCurrentLocation(): Promise<{latitude: number; longitude: number}>;
  openNavigation(latitude: number, longitude: number, label: string): Promise<void>;
  pickShopPhoto(): Promise<string>;
  exportBackup(password: string): Promise<void>;
  restoreBackup(password: string): Promise<void>;
};

const native = NativeModules.ApnaKarobar as ApnaKarobarNativeModule | undefined;

/**
 * Typed boundary for the Android-owned database, permissions, backup and navigation.
 * Native implementation is added before switching the launcher to React Native.
 */
export const businessStore = {
  isAvailable: Platform.OS === 'android' && Boolean(native),
  async getShops(): Promise<Shop[]> {
    if (!native) return [];
    return native.getShops();
  },
  async saveShop(shop: ShopDraft): Promise<number> {
    if (!native) throw new Error('Android data bridge abhi connect nahi hua.');
    return native.saveShop(shop);
  },
  async updateShop(shop: Shop): Promise<void> {
    if (!native) throw new Error('Android data bridge abhi connect nahi hua.');
    return native.updateShop(shop);
  },
  async deleteShop(shopId: number): Promise<void> {
    if (!native) throw new Error('Android data bridge abhi connect nahi hua.');
    return native.deleteShop(shopId);
  },
  async getShopTransactions(shopId: number): Promise<ShopTransaction[]> {
    if (!native) return [];
    return native.getShopTransactions(shopId);
  },
  async addShopSale(shopId: number, amount: number, quantity: number, unitPrice: number, note: string): Promise<void> {
    if (!native) throw new Error('Sales bridge abhi connect nahi hua.');
    return native.addShopSale(shopId, amount, quantity, unitPrice, note);
  },
  async addShopPayment(shopId: number, amount: number, note: string): Promise<void> {
    if (!native) throw new Error('Payment bridge abhi connect nahi hua.');
    return native.addShopPayment(shopId, amount, note);
  },
  async getProducts(): Promise<Product[]> {
    if (!native) return [];
    return native.getProducts();
  },
  async saveProduct(product: ProductDraft): Promise<number> {
    if (!native) throw new Error('Android inventory bridge abhi connect nahi hua.');
    return native.saveProduct(product);
  },
  async adjustStock(productId: number, quantity: number, type: 'IN' | 'OUT', note = ''): Promise<void> {
    if (!native) throw new Error('Android inventory bridge abhi connect nahi hua.');
    return native.adjustStock(productId, quantity, type, note);
  },
  async currentLocation() {
    if (!native) throw new Error('Location service abhi connect nahi hui.');
    return native.getCurrentLocation();
  },
  async navigate(shop: Shop) {
    if (!native) throw new Error('Navigation service abhi connect nahi hui.');
    return native.openNavigation(shop.latitude, shop.longitude, shop.name);
  },
  async pickShopPhoto(): Promise<string> {
    if (!native) throw new Error('Photo picker Android par available nahi.');
    return native.pickShopPhoto();
  },
  async exportBackup(password: string) {
    if (!native) throw new Error('Backup service abhi connect nahi hui.');
    return native.exportBackup(password);
  },
  async restoreBackup(password: string) {
    if (!native) throw new Error('Backup service abhi connect nahi hui.');
    return native.restoreBackup(password);
  },
};
