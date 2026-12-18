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
};

export type ShopDraft = Pick<Shop, 'name' | 'owner' | 'phone' | 'latitude' | 'longitude' | 'notes'>;

type ApnaKarobarNativeModule = {
  getShops(): Promise<Shop[]>;
  saveShop(shop: ShopDraft): Promise<number>;
  updateShop(shop: Shop): Promise<void>;
  deleteShop(shopId: number): Promise<void>;
  getCurrentLocation(): Promise<{latitude: number; longitude: number}>;
  openNavigation(latitude: number, longitude: number, label: string): Promise<void>;
  exportBackup(): Promise<void>;
  restoreBackup(): Promise<void>;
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
  async currentLocation() {
    if (!native) throw new Error('Location service abhi connect nahi hui.');
    return native.getCurrentLocation();
  },
  async navigate(shop: Shop) {
    if (!native) throw new Error('Navigation service abhi connect nahi hui.');
    return native.openNavigation(shop.latitude, shop.longitude, shop.name);
  },
  async exportBackup() {
    if (!native) throw new Error('Backup service abhi connect nahi hui.');
    return native.exportBackup();
  },
  async restoreBackup() {
    if (!native) throw new Error('Backup service abhi connect nahi hui.');
    return native.restoreBackup();
  },
};
