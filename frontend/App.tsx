import React, {useCallback, useEffect, useMemo, useState} from 'react';
import {requireNativeComponent} from 'react-native';
import {
  ActivityIndicator, Alert, FlatList, Image, KeyboardAvoidingView, Modal, PermissionsAndroid, Platform,
  Pressable, RefreshControl, ScrollView, StatusBar, StyleSheet, Text, TextInput, View, ViewProps,
} from 'react-native';
import {SafeAreaView} from 'react-native-safe-area-context';
import {
  ArrowDownLeft, ArrowUpRight, Bell, ChevronRight, CircleHelp, Compass,
  LayoutDashboard, MapPin, Moon, Plus, Search, Settings,
  Store, Sun, Wallet, X,
} from './src/components/Icons';
import {businessStore, Product, ProductDraft, Shop, ShopDraft, ShopTransaction} from './src/native/ApnaKarobar';
import {palette, radius, spacing} from './src/theme';
import {SHOP_CATEGORIES, getShopCategory} from './src/data/shopCategories';

type Tab = 'home' | 'shops' | 'inventory' | 'map' | 'settings';

const NativeShopMap = Platform.OS === 'android' ? requireNativeComponent<ViewProps & {shops: Shop[]; userLocation?: {latitude: number; longitude: number} | null; offlineDownloadRequest?: number; onOfflineMapStatus?: (event: {nativeEvent: {message: string; finished: boolean}}) => void; onMapCoordinateTap?: (event: {nativeEvent: {latitude: number; longitude: number}}) => void; onMapLongPress?: (event: {nativeEvent: {latitude: number; longitude: number}}) => void}>('ApnaKarobarMapView') : null;

const distanceMeters = (aLat: number, aLon: number, bLat: number, bLon: number) => {
  const toRadians = (value: number) => value * Math.PI / 180;
  const dLat = toRadians(bLat - aLat);
  const dLon = toRadians(bLon - aLon);
  const value = Math.sin(dLat / 2) ** 2 +
    Math.cos(toRadians(aLat)) * Math.cos(toRadians(bLat)) * Math.sin(dLon / 2) ** 2;
  return 6371000 * 2 * Math.atan2(Math.sqrt(value), Math.sqrt(1 - value));
};

const money = (amount: number) => 'Rs ' + Math.round(amount).toLocaleString('en-PK');

function ActionButton({label, onPress, kind = 'primary', icon}: {
  label: string; onPress: () => void; kind?: 'primary' | 'secondary' | 'quiet' | 'danger';
  icon?: React.ReactNode;
}) {
  return (
    <Pressable onPress={onPress} accessibilityRole="button"
      style={({pressed}) => [styles.actionButton, styles[kind], pressed && styles.pressed]}>
      {icon}{<Text style={[styles.actionText, kind !== 'primary' && kind !== 'danger' && styles.secondaryText]}>{label}</Text>}
    </Pressable>
  );
}

function StatCard({label, value, icon, tone}: {label: string; value: string; icon: React.ReactNode; tone: 'green' | 'blue' | 'amber'}) {
  return (
    <View style={styles.statCard}>
      <View style={[styles.statIcon, tone === 'green' ? styles.greenBg : tone === 'blue' ? styles.blueBg : styles.amberBg]}>{icon}</View>
      <Text style={styles.statLabel}>{label}</Text>
      <Text numberOfLines={1} adjustsFontSizeToFit style={styles.statValue}>{value}</Text>
    </View>
  );
}

function ShopCard({shop, onPress}: {shop: Shop; onPress: () => void}) {
  const due = Math.max(0, shop.totalSales - shop.totalPaid);
  return (
    <Pressable onPress={onPress} style={({pressed}) => [styles.shopCard, pressed && styles.pressed]}>
      {shop.photoPath ? <Image source={{uri: shop.photoPath}} style={[styles.shopAvatar, {overflow: 'hidden'}]}/> : <View style={styles.shopAvatar}><Text style={{fontSize: 23}}>{getShopCategory(shop.category).emoji}</Text></View>}
      <View style={styles.shopInfo}>
        <Text style={styles.shopName} numberOfLines={1}>{shop.name || 'Unnamed shop'}</Text>
        <Text style={styles.shopOwner} numberOfLines={1}>{getShopCategory(shop.category).label} · {shop.owner || shop.phone || 'Contact details not added'}</Text>
        <View style={styles.shopMeta}>
          <MapPin size={12} color={palette.muted}/>
          <Text style={styles.shopMetaText}>{shop.latitude.toFixed(4)}, {shop.longitude.toFixed(4)}</Text>
        </View>
      </View>
      <View style={styles.shopRight}>
        <Text style={styles.dueLabel}>Balance</Text>
        <Text style={[styles.dueValue, due > 0 ? {color: palette.amber} : {color: palette.brand}]}>{money(due)}</Text>
        <ChevronRight size={17} color={palette.muted}/>
      </View>
    </Pressable>
  );
}

function Field({label, value, onChangeText, keyboardType}: {
  label: string; value: string; onChangeText: (value: string) => void; keyboardType?: 'default' | 'phone-pad' | 'decimal-pad';
}) {
  return <View style={styles.fieldWrap}>
    <Text style={styles.fieldLabel}>{label}</Text>
    <TextInput value={value} onChangeText={onChangeText} placeholder={label}
      placeholderTextColor={palette.muted} keyboardType={keyboardType}
      style={styles.field} />
  </View>;
}

export default function App() {
  const [shops, setShops] = useState<Shop[]>([]);
  const [userLocation, setUserLocation] = useState<{latitude: number; longitude: number} | null>(null);
  const [offlineDownloadRequest, setOfflineDownloadRequest] = useState(0);
  const [offlineMapStatus, setOfflineMapStatus] = useState('Map area ko screen par set karke download karein.');
  const [offlineMapBusy, setOfflineMapBusy] = useState(false);
  const [mapSearchVisible, setMapSearchVisible] = useState(false);
  const [mapSearchQuery, setMapSearchQuery] = useState('');
  const [locating, setLocating] = useState(false);
  const [products, setProducts] = useState<Product[]>([]);
  const [productsLoading, setProductsLoading] = useState(false);
  const [inventoryQuery, setInventoryQuery] = useState('');
  const [lowStockOnly, setLowStockOnly] = useState(false);
  const [productModalVisible, setProductModalVisible] = useState(false);
  const [stockModalVisible, setStockModalVisible] = useState(false);
  const [stockSaving, setStockSaving] = useState(false);
  const [selectedProduct, setSelectedProduct] = useState<Product | null>(null);
  const [productSaving, setProductSaving] = useState(false);
  const [productDraft, setProductDraft] = useState({name: '', sku: '', unit: 'pcs', purchasePrice: '0', salePrice: '0', stockQuantity: '0', lowStockLevel: '5'});
  const [stockDraft, setStockDraft] = useState({quantity: '1', type: 'IN' as 'IN' | 'OUT', note: ''});
  const [backupChoiceVisible, setBackupChoiceVisible] = useState(false);
  const [backupPasswordVisible, setBackupPasswordVisible] = useState(false);
  const [backupMode, setBackupMode] = useState<'export' | 'restore'>('export');
  const [backupPassword, setBackupPassword] = useState('');
  const [backupBusy, setBackupBusy] = useState(false);
  const [tab, setTab] = useState<Tab>('home');
  const [query, setQuery] = useState('');
  const [loading, setLoading] = useState(true);
  const [refreshing, setRefreshing] = useState(false);
  const [dark, setDark] = useState(false);
  const [addVisible, setAddVisible] = useState(false);
  const [detailVisible, setDetailVisible] = useState(false);
  const [selectedShop, setSelectedShop] = useState<Shop | null>(null);
  const [selectedTransactions, setSelectedTransactions] = useState<ShopTransaction[]>([]);
  const [ledgerMode, setLedgerMode] = useState<'SALE' | 'PAYMENT'>('SALE');
  const [ledgerVisible, setLedgerVisible] = useState(false);
  const [ledgerSaving, setLedgerSaving] = useState(false);
  const [ledgerDraft, setLedgerDraft] = useState({amount: '', quantity: '', unitPrice: '', note: ''});
  const [editingShopId, setEditingShopId] = useState<number | null>(null);
  const [saving, setSaving] = useState(false);
  const [draft, setDraft] = useState({name: '', owner: '', phone: '', latitude: '24.8607', longitude: '67.0011', notes: '', photoPath: null as string | null, category: 'other'});

  const centerOnMyLocation = async () => {
    if (Platform.OS !== 'android') return;
    setLocating(true);
    try {
      const permission = await PermissionsAndroid.requestMultiple([
        PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION,
        PermissionsAndroid.PERMISSIONS.ACCESS_COARSE_LOCATION,
      ]);
      const granted = permission[PermissionsAndroid.PERMISSIONS.ACCESS_FINE_LOCATION] === PermissionsAndroid.RESULTS.GRANTED ||
        permission[PermissionsAndroid.PERMISSIONS.ACCESS_COARSE_LOCATION] === PermissionsAndroid.RESULTS.GRANTED;
      if (!granted) { Alert.alert('Location permission', 'Map par aapki location dikhane ke liye location permission allow karein.'); return; }
      const location = await businessStore.currentLocation();
      setUserLocation(location);
    } catch (error) {
      Alert.alert('Location available nahi', error instanceof Error ? error.message : 'GPS on karke dobara koshish karein.');
    } finally { setLocating(false); }
  };

  const loadProducts = useCallback(async () => {
    setProductsLoading(true);
    try { setProducts(await businessStore.getProducts()); }
    catch (error) { Alert.alert('Inventory load nahi hui', error instanceof Error ? error.message : 'Dobara koshish karein.'); }
    finally { setProductsLoading(false); }
  }, []);

  const loadShops = useCallback(async () => {
    try {
      const result = await businessStore.getShops();
      setShops(result);
    } catch (error) {
      Alert.alert('Data load nahi hua', error instanceof Error ? error.message : 'Dobara koshish karein.');
    } finally {
      setLoading(false);
      setRefreshing(false);
    }
  }, []);

  useEffect(() => { loadShops(); }, [loadShops]);
  useEffect(() => { if (tab === 'inventory') loadProducts(); }, [tab, loadProducts]);

  const refreshCurrentTab = useCallback(async () => {
    setRefreshing(true);
    try {
      await Promise.all([loadShops(), ...(tab === 'inventory' ? [loadProducts()] : [])]);
    } finally {
      setRefreshing(false);
    }
  }, [tab, loadProducts, loadShops]);

  const filtered = useMemo(() => shops.filter(shop =>
    [shop.name, shop.owner, shop.phone].some(value => value.toLowerCase().includes(query.toLowerCase()))
  ), [shops, query]);

  const mapSearchResults = useMemo(() => {
    const term = mapSearchQuery.trim().toLowerCase();
    return shops.filter(shop => !term || [shop.name, shop.owner, shop.phone].some(value => value.toLowerCase().includes(term)));
  }, [shops, mapSearchQuery]);

  const filteredProducts = useMemo(() => products.filter(product => {
    const term = inventoryQuery.trim().toLowerCase();
    const matchesQuery = !term || [product.name, product.sku, product.unit]
      .some(value => value.toLowerCase().includes(term));
    return matchesQuery && (!lowStockOnly || product.isLowStock);
  }), [products, inventoryQuery, lowStockOnly]);

  const totalSales = shops.reduce((sum, shop) => sum + shop.totalSales, 0);
  const totalPaid = shops.reduce((sum, shop) => sum + shop.totalPaid, 0);
  const totalDue = shops.reduce((sum, shop) => sum + Math.max(0, shop.totalSales - shop.totalPaid), 0);
  const inventoryCostValue = products.reduce((sum, product) => sum + product.purchasePrice * product.stockQuantity, 0);
  const inventoryRetailValue = products.reduce((sum, product) => sum + product.salePrice * product.stockQuantity, 0);
  const inventoryLowStockCount = products.filter(product => product.isLowStock).length;

  const createShop = async () => {
    if (!draft.name.trim()) { Alert.alert('Shop name required', 'Pehle shop ka naam likhein.'); return; }
    const payload: ShopDraft = {
      name: draft.name.trim(), owner: draft.owner.trim(), phone: draft.phone.trim(),
      latitude: Number(draft.latitude), longitude: Number(draft.longitude), notes: draft.notes.trim(), photoPath: draft.photoPath, category: draft.category,
    };
    if (!Number.isFinite(payload.latitude) || !Number.isFinite(payload.longitude) ||
        Math.abs(payload.latitude) > 90 || Math.abs(payload.longitude) > 180) {
      Alert.alert('Location invalid', 'Latitude aur longitude check karein.'); return;
    }
    setSaving(true);
    try {
      if (editingShopId !== null && selectedShop) {
        await businessStore.updateShop({...selectedShop, ...payload, id: editingShopId});
      } else {
        await businessStore.saveShop(payload);
      }
      setAddVisible(false);
      setEditingShopId(null);
      setSelectedShop(null);
      setDraft({name: '', owner: '', phone: '', latitude: '24.8607', longitude: '67.0011', notes: '', photoPath: null, category: 'other'});
      await loadShops();
    } catch (error) {
      Alert.alert('Shop save nahi hui', error instanceof Error ? error.message : 'Android data bridge connect hone ke baad save chalega.');
    } finally { setSaving(false); }
  };

  const beginAddShop = () => {
    setEditingShopId(null);
    setSelectedShop(null);
    setDraft({name: '', owner: '', phone: '', latitude: String(userLocation?.latitude ?? 24.8607), longitude: String(userLocation?.longitude ?? 67.0011), notes: '', photoPath: null, category: 'other'});
    setAddVisible(true);
  };
  const openShop = (shop: Shop) => {
    setSelectedShop(shop); setDetailVisible(true);
    businessStore.getShopTransactions(shop.id).then(setSelectedTransactions).catch(error =>
      Alert.alert('Ledger load nahi hua', error instanceof Error ? error.message : 'Dobara koshish karein.'));
  };
  const beginLedgerEntry = (mode: 'SALE' | 'PAYMENT') => {
    setLedgerMode(mode); setLedgerDraft({amount: '', quantity: '', unitPrice: '', note: ''}); setLedgerVisible(true);
  };
  const saveLedgerEntry = async () => {
    if (!selectedShop || ledgerSaving) return;
    const amount = Number(ledgerDraft.amount);
    const quantity = Number(ledgerDraft.quantity || 0);
    const unitPrice = Number(ledgerDraft.unitPrice || 0);
    if (!Number.isFinite(amount) || amount <= 0 ||
        (ledgerMode === 'SALE' && (!Number.isFinite(quantity) || quantity < 0 || !Number.isFinite(unitPrice) || unitPrice < 0))) {
      Alert.alert('Amount check karein', 'Amount zero se zyada hona chahiye; quantity aur rate valid honay chahiye.'); return;
    }
    setLedgerSaving(true);
    try {
      if (ledgerMode === 'SALE') await businessStore.addShopSale(selectedShop.id, amount, quantity, unitPrice, ledgerDraft.note.trim());
      else await businessStore.addShopPayment(selectedShop.id, amount, ledgerDraft.note.trim());
      const [freshShops, history] = await Promise.all([businessStore.getShops(), businessStore.getShopTransactions(selectedShop.id)]);
      setShops(freshShops); setSelectedShop(freshShops.find(item => item.id === selectedShop.id) || selectedShop);
      setSelectedTransactions(history); setLedgerVisible(false);
    } catch (error) { Alert.alert('Entry save nahi hui', error instanceof Error ? error.message : 'Dobara koshish karein.'); }
    finally { setLedgerSaving(false); }
  };
  const editSelectedShop = () => {
    if (!selectedShop) return;
    setDraft({
      name: selectedShop.name, owner: selectedShop.owner, phone: selectedShop.phone,
      latitude: String(selectedShop.latitude), longitude: String(selectedShop.longitude), notes: selectedShop.notes, photoPath: selectedShop.photoPath ?? null, category: selectedShop.category ?? 'other',
    });
    setEditingShopId(selectedShop.id);
    setDetailVisible(false);
    setAddVisible(true);
  };
  const removeSelectedShop = () => {
    if (!selectedShop) return;
    Alert.alert('Delete shop?', 'Is shop ka ledger bhi delete ho jayega. Yeh action undo nahi ho sakta.', [
      {text: 'Cancel', style: 'cancel'},
      {text: 'Delete', style: 'destructive', onPress: async () => {
        try {
          await businessStore.deleteShop(selectedShop.id);
          setDetailVisible(false); setSelectedShop(null); await loadShops();
        } catch (error) {
          Alert.alert('Delete nahi hua', error instanceof Error ? error.message : 'Dobara koshish karein.');
        }
      }},
    ]);
  };

  const beginAddProduct = () => {
    setSelectedProduct(null);
    setProductDraft({name: '', sku: '', unit: 'pcs', purchasePrice: '0', salePrice: '0', stockQuantity: '0', lowStockLevel: '5'});
    setProductModalVisible(true);
  };
  const editProduct = (product: Product) => {
    setSelectedProduct(product);
    setProductDraft({name: product.name, sku: product.sku, unit: product.unit, purchasePrice: String(product.purchasePrice), salePrice: String(product.salePrice), stockQuantity: String(product.stockQuantity), lowStockLevel: String(product.lowStockLevel)});
    setProductModalVisible(true);
  };
  const saveProduct = async () => {
    const values = [productDraft.purchasePrice, productDraft.salePrice, productDraft.stockQuantity, productDraft.lowStockLevel].map(Number);
    if (!productDraft.name.trim() || values.some(value => !Number.isFinite(value) || value < 0)) {
      Alert.alert('Product details check karein', 'Naam zaroori hai aur prices/stock zero ya us se zyada honay chahiye.'); return;
    }
    setProductSaving(true);
    const payload: ProductDraft = {
      id: selectedProduct?.id ?? 0, name: productDraft.name.trim(), sku: productDraft.sku.trim(),
      unit: productDraft.unit.trim() || 'pcs', purchasePrice: values[0], salePrice: values[1],
      stockQuantity: values[2], lowStockLevel: values[3], createdAt: selectedProduct?.createdAt ?? Date.now(),
    };
    try { await businessStore.saveProduct(payload); setProductModalVisible(false); await loadProducts(); }
    catch (error) { Alert.alert('Product save nahi hua', error instanceof Error ? error.message : 'Dobara koshish karein.'); }
    finally { setProductSaving(false); }
  };
  const openStockAdjustment = (product: Product, type: 'IN' | 'OUT') => {
    setSelectedProduct(product); setStockDraft({quantity: '1', type, note: ''}); setStockModalVisible(true);
  };
  const applyStockAdjustment = async () => {
    if (stockSaving) return;
    const quantity = Number(stockDraft.quantity);
    if (!selectedProduct || !Number.isFinite(quantity) || quantity <= 0) { Alert.alert('Quantity invalid', 'Quantity zero se zyada honi chahiye.'); return; }
    if (stockDraft.type === 'OUT' && quantity > selectedProduct.stockQuantity) { Alert.alert('Stock kam hai', 'Available stock se zyada quantity issue nahi kar sakte.'); return; }
    setStockSaving(true);
    try {
      await businessStore.adjustStock(selectedProduct.id, quantity, stockDraft.type, stockDraft.note.trim());
      setStockModalVisible(false);
      await loadProducts();
    } catch (error) {
      Alert.alert('Stock update nahi hua', error instanceof Error ? error.message : 'Dobara koshish karein.');
    } finally {
      setStockSaving(false);
    }
  };

  const startBackup = (mode: 'export' | 'restore') => {
    setBackupMode(mode); setBackupPassword(''); setBackupChoiceVisible(false); setBackupPasswordVisible(true);
  };
  const submitBackup = async () => {
    if (backupPassword.length < 8) { Alert.alert('Password kamzor hai', 'Kam az kam 8 characters ka password likhein.'); return; }
    const run = async () => {
      setBackupBusy(true);
      try {
        if (backupMode === 'export') await businessStore.exportBackup(backupPassword);
        else await businessStore.restoreBackup(backupPassword);
        setBackupPasswordVisible(false); setBackupPassword('');
        if (backupMode === 'restore') { await loadShops(); await loadProducts(); }
        Alert.alert(backupMode === 'export' ? 'Backup saved' : 'Restore complete',
          backupMode === 'export' ? 'Encrypted backup file aapki selected location par save ho gayi.' : 'Backup records local database mein merge ho gaye.');
      } catch (error) {
        Alert.alert(backupMode === 'export' ? 'Backup nahi bana' : 'Restore nahi hua',
          error instanceof Error ? error.message : 'Password ya selected file check karein.');
      } finally { setBackupBusy(false); }
    };
    if (backupMode === 'restore') {
      Alert.alert('Restore backup?', 'Restore existing records ko backup ke records ke saath merge karta hai. Kuch matching records update ho sakte hain. Pehle current data ka backup rakh lein.', [
        {text: 'Cancel', style: 'cancel'}, {text: 'Choose backup', onPress: run},
      ]);
    } else { await run(); }
  };

  const pageTitle = tab === 'home' ? 'Overview' : tab === 'shops' ? 'My shops' : tab === 'inventory' ? 'Inventory' : tab === 'map' ? 'Shop map' : 'Settings';

  return (
    <SafeAreaView style={[styles.safe, dark && styles.darkSafe]}>
      <StatusBar barStyle={dark ? 'light-content' : 'dark-content'} backgroundColor={dark ? palette.darkCanvas : palette.canvas}/>
      <View style={styles.header}>
        <View style={styles.brandRow}>
          <View style={styles.brandMark}><Store size={21} color="#FFFFFF"/></View>
          <View><Text style={styles.brandName}>Apna Karobar</Text><Text style={styles.brandSub}>YOUR BUSINESS, ORGANIZED</Text></View>
        </View>
        <Pressable accessibilityLabel="Notifications" style={styles.headerIcon}><Bell size={19} color={palette.ink}/></Pressable>
      </View>

      <View style={styles.pageHeading}>
        <View><Text style={styles.pageTitle}>{pageTitle}</Text><Text style={styles.pageSub}>Assalam-o-Alaikum · Aaj ka business snapshot</Text></View>
        <Pressable style={styles.filterButton} onPress={() => setDark(value => !value)} accessibilityLabel="Toggle theme">
          {dark ? <Sun size={18} color={palette.brand}/> : <Moon size={18} color={palette.brand}/>}
        </Pressable>
      </View>

      {tab === 'home' || tab === 'shops' ? (
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled" refreshControl={<RefreshControl refreshing={refreshing} onRefresh={refreshCurrentTab} tintColor={palette.brand} colors={[palette.brand]}/> }>
          {tab === 'home' && <>
            <View style={styles.hero}>
              <View style={styles.heroTop}><Text style={styles.heroEyebrow}>BUSINESS AT A GLANCE</Text><View style={styles.livePill}><View style={styles.liveDot}/><Text style={styles.liveText}>ON DEVICE</Text></View></View>
              <Text style={styles.heroTitle}>Your business,{"\n"}at your fingertips.</Text>
              <Text style={styles.heroCaption}>Shop records stay on this phone. Works offline.</Text>
              <View style={styles.heroFooter}><Text style={styles.heroFooterText}>{shops.length} shops saved locally</Text><Store size={18} color="#CDE8D7"/></View>
            </View>
            <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>Business summary</Text><Text style={styles.sectionHint}>All-time totals</Text></View>
            <View style={styles.statsGrid}>
              <StatCard label="Total sales" value={money(totalSales)} tone="green" icon={<ArrowUpRight size={17} color={palette.brand}/>}/>
              <StatCard label="Received" value={money(totalPaid)} tone="blue" icon={<ArrowDownLeft size={17} color={palette.blue}/>}/>
              <StatCard label="Outstanding" value={money(totalDue)} tone="amber" icon={<Wallet size={17} color={palette.amber}/>}/>
            </View>
          </>}
          <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>{tab === 'home' ? 'Recent shops' : 'All shops'}</Text><Text style={styles.sectionHint}>{filtered.length} found</Text></View>
          <View style={styles.searchBox}><Search size={18} color={palette.muted}/><TextInput value={query} onChangeText={setQuery} placeholder="Search shop, owner or phone" placeholderTextColor={palette.muted} style={styles.searchInput}/>{query.length > 0 && <Pressable onPress={() => setQuery('')}><X size={17} color={palette.muted}/></Pressable>}</View>
          {loading ? <ActivityIndicator color={palette.brand} style={{marginTop: 34}}/> :
            filtered.length === 0 ? <View style={styles.emptyCard}>
              <View style={styles.emptyIcon}><Store size={27} color={palette.brand}/></View>
              <Text style={styles.emptyTitle}>{query ? 'No matching shops' : 'Your shop list starts here'}</Text>
              <Text style={styles.emptyText}>{query ? 'Search with another name or phone number.' : 'Save your first shop and keep its location and customer details together.'}</Text>
              {!query && <ActionButton label="Add your first shop" icon={<Plus size={17} color="#FFFFFF"/>} onPress={beginAddShop}/>}
            </View> : <FlatList data={tab === 'home' ? filtered.slice(0, 4) : filtered} keyExtractor={item => String(item.id)}
              scrollEnabled={false} renderItem={({item}) => <ShopCard shop={item} onPress={() => openShop(item)}/>}
              ItemSeparatorComponent={() => <View style={{height: 9}}/>}/>
          }
          <View style={styles.footerNote}><CircleHelp size={15} color={palette.muted}/><Text style={styles.footerNoteText}>Need help? Your records remain stored locally on your device.</Text></View>
        </ScrollView>
      ) : tab === 'inventory' ? (
        <ScrollView contentContainerStyle={styles.content} keyboardShouldPersistTaps="handled">
          <View style={styles.hero}>
            <View style={styles.heroTop}><Text style={styles.heroEyebrow}>LOCAL PRODUCT STOCK</Text><View style={styles.livePill}><View style={styles.liveDot}/><Text style={styles.liveText}>ON DEVICE</Text></View></View>
            <Text style={styles.heroTitle}>Inventory,{"\n"}under control.</Text>
            <Text style={styles.heroCaption}>Products and stock movements are saved in this phone's SQLite database.</Text>
            <View style={styles.heroFooter}><Text style={styles.heroFooterText}>{products.length} products · {products.filter(item => item.isLowStock).length} low stock</Text><Wallet size={18} color="#CDE8D7"/></View>
          </View>
          <View style={styles.statsGrid}>
            <View style={styles.statCard}><View style={[styles.statIcon, styles.greenBg]}><Wallet size={16} color={palette.brand}/></View><Text style={styles.statLabel}>Stock cost value</Text><Text style={styles.statValue} numberOfLines={1}>{money(inventoryCostValue)}</Text></View>
            <View style={styles.statCard}><View style={[styles.statIcon, styles.blueBg]}><ArrowUpRight size={16} color={palette.blue}/></View><Text style={styles.statLabel}>Retail value</Text><Text style={styles.statValue} numberOfLines={1}>{money(inventoryRetailValue)}</Text></View>
            <View style={styles.statCard}><View style={[styles.statIcon, styles.amberBg]}><Bell size={16} color={palette.amber}/></View><Text style={styles.statLabel}>Low stock</Text><Text style={styles.statValue}>{inventoryLowStockCount} products</Text></View>
          </View>
          <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>Products</Text><Text style={styles.sectionHint}>{filteredProducts.length} of {products.length}</Text></View>
          <View style={styles.searchBox}><Search size={18} color={palette.muted}/><TextInput value={inventoryQuery} onChangeText={setInventoryQuery} placeholder="Search product, SKU or unit" placeholderTextColor={palette.muted} style={styles.searchInput}/>{inventoryQuery.length > 0 && <Pressable onPress={() => setInventoryQuery('')}><X size={17} color={palette.muted}/></Pressable>}</View>
          <View style={{flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 12}}>
            <Text style={styles.shopMetaText}>{products.filter(item => item.isLowStock).length} products need restocking</Text>
            <ActionButton label={lowStockOnly ? 'Show all' : 'Low stock only'} kind={lowStockOnly ? 'primary' : 'secondary'} onPress={() => setLowStockOnly(value => !value)}/>
          </View>
          {productsLoading ? <ActivityIndicator color={palette.brand} style={{marginTop: 34}}/> : products.length === 0 ? (
            <View style={styles.emptyCard}><View style={styles.emptyIcon}><Wallet size={27} color={palette.brand}/></View><Text style={styles.emptyTitle}>No products added</Text><Text style={styles.emptyText}>Add your first product to track purchase price, sale price and available stock.</Text><ActionButton label="Add first product" icon={<Plus size={17} color="#FFFFFF"/>} onPress={beginAddProduct}/></View>
          ) : filteredProducts.length === 0 ? (
            <View style={styles.emptyCard}><Text style={styles.emptyTitle}>{lowStockOnly ? 'No low-stock products' : 'No matching products'}</Text><Text style={styles.emptyText}>{lowStockOnly ? 'All products are above their low-stock level.' : 'Search with another product name, SKU or unit.'}</Text><ActionButton label="Clear filters" kind="secondary" onPress={() => {setInventoryQuery(''); setLowStockOnly(false);}}/></View>
          ) : filteredProducts.map(product => (
            <View key={product.id} style={styles.productCard}>
              <Pressable style={styles.productMain} onPress={() => editProduct(product)}>
                <View style={styles.shopAvatar}><Wallet size={19} color={palette.brand}/></View>
                <View style={styles.shopInfo}><Text style={styles.shopName} numberOfLines={1}>{product.name}</Text><Text style={styles.shopOwner}>{product.sku ? `SKU ${product.sku} · ` : ''}{money(product.salePrice)} / {product.unit}</Text><Text style={styles.shopMetaText}>Purchase {money(product.purchasePrice)} · Low-stock alert at {product.lowStockLevel}</Text></View>
                <View style={styles.shopRight}><Text style={styles.dueLabel}>IN STOCK</Text><Text style={[styles.dueValue, {color: product.isLowStock ? palette.amber : palette.brand}]}>{product.stockQuantity} {product.unit}</Text><Text style={styles.dueLabel}>{product.isLowStock ? 'LOW STOCK' : 'AVAILABLE'}</Text></View>
              </Pressable>
              <View style={styles.productActions}><ActionButton label="Stock in" kind="secondary" onPress={() => openStockAdjustment(product, 'IN')}/><ActionButton label="Stock out" kind="secondary" onPress={() => openStockAdjustment(product, 'OUT')}/><ActionButton label="Edit" kind="quiet" onPress={() => editProduct(product)}/></View>
            </View>
          ))}
          <View style={styles.footerNote}><CircleHelp size={15} color={palette.muted}/><Text style={styles.footerNoteText}>Stock changes are recorded through the existing native inventory database.</Text></View>
        </ScrollView>
      ) : tab === 'map' ? (
        <View style={{flex: 1, backgroundColor: palette.canvas}}>
          {NativeShopMap ? <NativeShopMap style={{flex: 1}} shops={shops} userLocation={userLocation} offlineDownloadRequest={offlineDownloadRequest} onOfflineMapStatus={event => { setOfflineMapStatus(event.nativeEvent.message); setOfflineMapBusy(!event.nativeEvent.finished); }} onMapCoordinateTap={event => {
            const {latitude, longitude} = event.nativeEvent;
            const nearestShop = shops
              .map(shop => ({shop, distance: distanceMeters(latitude, longitude, shop.latitude, shop.longitude)}))
              .sort((a, b) => a.distance - b.distance)[0];
            if (nearestShop && nearestShop.distance <= 60) openShop(nearestShop.shop);
          }} onMapLongPress={event => {
            const {latitude, longitude} = event.nativeEvent;
            setEditingShopId(null);
            setSelectedShop(null);
            setDraft({name: '', owner: '', phone: '', latitude: latitude.toFixed(6), longitude: longitude.toFixed(6), notes: '', photoPath: null, category: 'other'});
            setAddVisible(true);
          }}/>: (
            <View style={styles.mapPlaceholder}>
              <View style={styles.mapPlaceholderIcon}><Compass size={34} color={palette.brand}/></View>
              <Text style={styles.emptyTitle}>Map Android par available hai</Text>
              <Text style={styles.emptyText}>Shop locations local database se map par load hoti hain.</Text>
            </View>
          )}
          <View style={{position: 'absolute', top: 14, left: 14, right: 14, flexDirection: 'row', justifyContent: 'space-between', zIndex: 10}}>
            <View style={{flexDirection: 'row', gap: 8}}>
              <ActionButton label="Add shop" kind="primary" icon={<Plus size={16} color="#FFFFFF"/>} onPress={beginAddShop}/>
              <ActionButton label="Find shop" kind="secondary" icon={<Search size={16} color={palette.brand}/>} onPress={() => setMapSearchVisible(value => !value)}/>
            </View>
            <ActionButton label={locating ? 'Locating…' : 'My location'} kind="secondary" icon={<MapPin size={16} color={palette.brand}/>} onPress={centerOnMyLocation}/>
          </View>
          {mapSearchVisible && <View style={{position: 'absolute', top: 68, left: 14, right: 14, zIndex: 20, backgroundColor: palette.surface, borderRadius: 16, borderWidth: 1, borderColor: palette.line, padding: 10, maxHeight: 300, elevation: 8}}>
            <View style={{flexDirection: 'row', alignItems: 'center', gap: 8, paddingHorizontal: 10, borderRadius: 11, backgroundColor: palette.canvas}}>
              <Search size={16} color={palette.muted}/>
              <TextInput value={mapSearchQuery} onChangeText={setMapSearchQuery} placeholder="Shop name, owner ya phone search karein" placeholderTextColor={palette.muted} style={{flex: 1, color: palette.ink, paddingVertical: 9, fontSize: 12}}/>
              <Pressable onPress={() => {setMapSearchQuery(''); setMapSearchVisible(false);}}><X size={17} color={palette.muted}/></Pressable>
            </View>
            <ScrollView keyboardShouldPersistTaps="handled" style={{maxHeight: 235}}>
              {mapSearchResults.length === 0 ? <Text style={{padding: 14, color: palette.muted, fontSize: 12}}>Koi shop nahi mili.</Text> : mapSearchResults.map(shop => <Pressable key={shop.id} onPress={() => {
                setUserLocation({latitude: shop.latitude, longitude: shop.longitude});
                setMapSearchVisible(false);
                setMapSearchQuery('');
              }} style={{flexDirection: 'row', alignItems: 'center', gap: 10, paddingVertical: 11, paddingHorizontal: 8, borderBottomWidth: 1, borderBottomColor: palette.line}}>
                <Text style={{fontSize: 20}}>{getShopCategory(shop.category).emoji}</Text>
                <View style={{flex: 1}}><Text numberOfLines={1} style={{color: palette.ink, fontWeight: '700', fontSize: 13}}>{shop.name}</Text><Text numberOfLines={1} style={{color: palette.muted, fontSize: 11}}>{shop.owner || shop.phone || getShopCategory(shop.category).label}</Text></View>
                <ChevronRight size={16} color={palette.muted}/>
              </Pressable>)}
            </ScrollView>
          </View>}
          <View style={{paddingHorizontal: 16, paddingVertical: 10, backgroundColor: palette.surface, gap: 8}}>
            <Text style={styles.shopMetaText}>Map par 3 seconds press karein to red pin lagay aur shop save karein · {shops.length} saved shops</Text>
            <View style={{flexDirection: 'row', alignItems: 'center', gap: 8}}>
              <View style={{flex: 1}}><Text style={styles.shopMetaText}>{offlineMapStatus}</Text></View>
              <ActionButton label={offlineMapBusy ? 'Downloading…' : 'Save offline area'} kind="secondary" onPress={() => { if (!offlineMapBusy) setOfflineDownloadRequest(value => value + 1); }}/>
            </View>
          </View>
        </View>
      ) : (
        <ScrollView contentContainerStyle={styles.content}>
          <View style={styles.settingsCard}>
            <View style={styles.settingsIcon}><Sun size={20} color={palette.brand}/></View>
            <View style={{flex: 1}}><Text style={styles.shopName}>Appearance</Text><Text style={styles.shopOwner}>Switch between light and dark theme</Text></View>
            <ActionButton label={dark ? 'Dark' : 'Light'} kind="secondary" onPress={() => setDark(value => !value)}/>
          </View>
          <View style={styles.settingsCard}>
            <View style={styles.settingsIcon}><Wallet size={20} color={palette.brand}/></View>
            <View style={{flex: 1}}><Text style={styles.shopName}>Encrypted backup</Text><Text style={styles.shopOwner}>AES-GCM encrypted · Stored where you choose</Text></View>
            <ChevronRight color={palette.muted}/>
          </View>
          <View style={styles.backupActions}>
            <ActionButton label="Create backup" onPress={() => setBackupChoiceVisible(true)} />
            <ActionButton label="Restore backup" kind="secondary" onPress={() => startBackup('restore')}/>
          </View>
          <Text style={styles.settingsFoot}>Keep your password safe. It cannot be recovered if forgotten.</Text>
          <Text style={styles.settingsFoot}>Apna Karobar · Offline-first business notebook</Text>
        </ScrollView>
      )}

      {tab !== 'map' && tab !== 'settings' && <Pressable accessibilityRole="button" onPress={() => tab === 'inventory' ? beginAddProduct() : beginAddShop()} style={({pressed}) => [styles.fab, pressed && styles.pressed]}>
        <Plus size={23} color="#FFFFFF"/><Text style={styles.fabText}>{tab === 'inventory' ? 'Add product' : 'Add shop'}</Text>
      </Pressable>}

      <View style={styles.bottomBar}>
        {([
          ['home', LayoutDashboard, 'Home'], ['shops', Store, 'Shops'],
          ['inventory', Wallet, 'Stock'], ['map', MapPin, 'Map'], ['settings', Settings, 'Settings'],
        ] as const).map(([key, Icon, label]) => (
          <Pressable key={key} onPress={() => setTab(key)} style={styles.tabItem}>
            <View style={[styles.tabIconWrap, tab === key && styles.tabIconActive]}><Icon size={19} color={tab === key ? palette.brand : palette.muted}/></View>
            <Text style={[styles.tabLabel, tab === key && styles.tabLabelActive]}>{label}</Text>
          </Pressable>
        ))}
      </View>

      <Modal visible={backupChoiceVisible} transparent animationType="fade" onRequestClose={() => setBackupChoiceVisible(false)}>
        <View style={styles.modalRoot}><Pressable style={styles.modalScrim} onPress={() => setBackupChoiceVisible(false)}/>
          <View style={styles.sheet}><View style={styles.sheetHandle}/>
            <Text style={styles.sheetTitle}>Encrypted backup</Text>
            <Text style={styles.sheetSub}>Create a protected copy or restore a previous backup.</Text>
            <View style={styles.backupActions}>
              <ActionButton label="Create new backup" onPress={() => startBackup('export')}/>
              <ActionButton label="Restore from file" kind="secondary" onPress={() => startBackup('restore')}/>
            </View>
          </View>
        </View>
      </Modal>

      <Modal visible={backupPasswordVisible} transparent animationType="slide" onRequestClose={() => !backupBusy && setBackupPasswordVisible(false)}>
        <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={styles.modalRoot}>
          <Pressable style={styles.modalScrim} onPress={() => !backupBusy && setBackupPasswordVisible(false)}/>
          <View style={styles.sheet}><View style={styles.sheetHandle}/>
            <View style={styles.sheetHeader}><View><Text style={styles.sheetTitle}>{backupMode === 'export' ? 'Protect your backup' : 'Unlock your backup'}</Text><Text style={styles.sheetSub}>{backupMode === 'export' ? 'Create a password for this encrypted file.' : 'Enter the password used when this backup was created.'}</Text></View><Pressable disabled={backupBusy} onPress={() => setBackupPasswordVisible(false)} style={styles.closeButton}><X size={19} color={palette.ink}/></Pressable></View>
            <TextInput value={backupPassword} onChangeText={setBackupPassword} secureTextEntry autoCapitalize="none" autoCorrect={false} placeholder="Backup password (8+ characters)" placeholderTextColor={palette.muted} style={styles.field}/>
            <Text style={styles.bridgeHint}>Your password is used locally to encrypt or decrypt the backup. Apna Karobar does not upload your data.</Text>
            <View style={styles.sheetActions}><ActionButton label="Cancel" kind="secondary" onPress={() => setBackupPasswordVisible(false)}/><View style={{flex: 1}}/><ActionButton label={backupBusy ? 'Please wait…' : backupMode === 'export' ? 'Choose save location' : 'Choose backup file'} onPress={submitBackup} icon={backupBusy ? <ActivityIndicator size="small" color="#FFFFFF"/> : <Wallet size={16} color="#FFFFFF"/>}/></View>
          </View>
        </KeyboardAvoidingView>
      </Modal>

      <Modal visible={productModalVisible} animationType="slide" transparent onRequestClose={() => setProductModalVisible(false)}>
        <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={styles.modalRoot}>
          <Pressable style={styles.modalScrim} onPress={() => setProductModalVisible(false)}/>
          <View style={styles.sheet}><View style={styles.sheetHandle}/>
            <View style={styles.sheetHeader}><View><Text style={styles.sheetTitle}>{selectedProduct ? 'Edit product' : 'Add product'}</Text><Text style={styles.sheetSub}>Product details stay on this device</Text></View><Pressable onPress={() => setProductModalVisible(false)} style={styles.closeButton}><X size={19} color={palette.ink}/></Pressable></View>
            <ScrollView keyboardShouldPersistTaps="handled">
              <Field label="Product name *" value={productDraft.name} onChangeText={name => setProductDraft({...productDraft, name})}/>
              <View style={styles.fieldRow}><View style={{flex: 1}}><Field label="SKU / Code" value={productDraft.sku} onChangeText={sku => setProductDraft({...productDraft, sku})}/></View><View style={{flex: 1}}><Field label="Unit" value={productDraft.unit} onChangeText={unit => setProductDraft({...productDraft, unit})}/></View></View>
              <View style={styles.fieldRow}><View style={{flex: 1}}><Field label="Purchase price" value={productDraft.purchasePrice} keyboardType="decimal-pad" onChangeText={purchasePrice => setProductDraft({...productDraft, purchasePrice})}/></View><View style={{flex: 1}}><Field label="Sale price" value={productDraft.salePrice} keyboardType="decimal-pad" onChangeText={salePrice => setProductDraft({...productDraft, salePrice})}/></View></View>
              {!selectedProduct && <Field label="Opening stock" value={productDraft.stockQuantity} keyboardType="decimal-pad" onChangeText={stockQuantity => setProductDraft({...productDraft, stockQuantity})}/>}<Field label="Low-stock level" value={productDraft.lowStockLevel} keyboardType="decimal-pad" onChangeText={lowStockLevel => setProductDraft({...productDraft, lowStockLevel})}/>{!!selectedProduct && <Text style={styles.bridgeHint}>Stock ko Stock in / Stock out se update karein. Is se movement history bhi record hoti hai.</Text>}
              <View style={styles.sheetActions}><ActionButton label="Cancel" kind="secondary" onPress={() => setProductModalVisible(false)}/><View style={{flex: 1}}/><ActionButton label={productSaving ? 'Saving…' : selectedProduct ? 'Update product' : 'Save product'} onPress={saveProduct} icon={productSaving ? <ActivityIndicator size="small" color="#FFFFFF"/> : <Plus size={16} color="#FFFFFF"/>}/></View>
            </ScrollView>
          </View>
        </KeyboardAvoidingView>
      </Modal>

      <Modal visible={stockModalVisible} animationType="slide" transparent onRequestClose={() => setStockModalVisible(false)}>
        <View style={styles.modalRoot}><Pressable style={styles.modalScrim} onPress={() => setStockModalVisible(false)}/>
          <View style={styles.sheet}><View style={styles.sheetHandle}/>
            <View style={styles.sheetHeader}><View><Text style={styles.sheetTitle}>{stockDraft.type === 'IN' ? 'Add stock' : 'Issue stock'}</Text><Text style={styles.sheetSub}>{selectedProduct?.name} · Available {selectedProduct?.stockQuantity ?? 0} {selectedProduct?.unit}</Text></View><Pressable onPress={() => setStockModalVisible(false)} style={styles.closeButton}><X size={19} color={palette.ink}/></Pressable></View>
            <Field label="Quantity *" value={stockDraft.quantity} keyboardType="decimal-pad" onChangeText={quantity => setStockDraft({...stockDraft, quantity})}/>
            <Field label="Note (optional)" value={stockDraft.note} onChangeText={note => setStockDraft({...stockDraft, note})}/>
            <View style={styles.sheetActions}><ActionButton label="Cancel" kind="secondary" onPress={() => setStockModalVisible(false)}/><View style={{flex: 1}}/><ActionButton label={stockSaving ? 'Updating…' : stockDraft.type === 'IN' ? 'Confirm stock in' : 'Confirm stock out'} onPress={applyStockAdjustment} icon={stockSaving ? <ActivityIndicator size="small" color="#FFFFFF"/> : undefined}/></View>
          </View>
        </View>
      </Modal>

      <Modal visible={addVisible} animationType="slide" transparent onRequestClose={() => { setAddVisible(false); setEditingShopId(null); }}>
        <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={styles.modalRoot}>
          <Pressable style={styles.modalScrim} onPress={() => { setAddVisible(false); setEditingShopId(null); }}/>
          <View style={styles.sheet}>
            <View style={styles.sheetHandle}/>
            <View style={styles.sheetHeader}><View><Text style={styles.sheetTitle}>{editingShopId === null ? 'Add new shop' : 'Edit shop'}</Text><Text style={styles.sheetSub}>{editingShopId === null ? 'Save a business to your local directory' : 'Update this shop record on your phone'}</Text></View><Pressable onPress={() => setAddVisible(false)} style={styles.closeButton}><X size={19} color={palette.ink}/></Pressable></View>
            <ScrollView keyboardShouldPersistTaps="handled">
              <View style={{flexDirection: 'row', alignItems: 'center', gap: 12, marginBottom: 12}}>{draft.photoPath ? <Image source={{uri: draft.photoPath}} style={{width: 64, height: 64, borderRadius: 14}}/> : <View style={[styles.shopAvatar, {width: 64, height: 64}]}><Store size={25} color={palette.brand}/></View>}<View style={{flex: 1}}><Text style={styles.fieldLabel}>Shop photo</Text><Text style={styles.shopMetaText}>Phone se image select karein</Text><View style={{flexDirection: 'row', flexWrap: 'wrap', gap: 7, marginTop: 5}}><ActionButton label={draft.photoPath ? 'Change photo' : 'Choose photo'} kind="secondary" onPress={async () => {try {const photoPath = await businessStore.pickShopPhoto(); setDraft(current => ({...current, photoPath}));} catch (error) {if (!(error instanceof Error) || !error.message.toLowerCase().includes('cancel')) Alert.alert('Photo select nahi hui', error instanceof Error ? error.message : 'Dobara koshish karein.');}}}/>{!!draft.photoPath && <ActionButton label="Remove" kind="quiet" onPress={() => setDraft(current => ({...current, photoPath: null}))}/>}</View></View></View>
              <View style={{marginBottom: 14}}>
<Text style={styles.fieldLabel}>Shop category · 50 icons</Text>
<View style={{flexDirection: 'row', flexWrap: 'wrap', gap: 7, marginTop: 8}}>
{SHOP_CATEGORIES.map(category => <Pressable key={category.id} onPress={() => setDraft(current => ({...current, category: category.id}))} style={{width: '18%', minWidth: 54, alignItems: 'center', paddingVertical: 9, borderRadius: 12, borderWidth: draft.category === category.id ? 2 : 1, borderColor: draft.category === category.id ? palette.brand : palette.line, backgroundColor: draft.category === category.id ? '#E8F3EC' : palette.surface}}>
<Text style={{fontSize: 23}}>{category.emoji}</Text><Text numberOfLines={2} style={{fontSize: 9, color: palette.ink, textAlign: 'center', marginTop: 4}}>{category.label}</Text>
</Pressable>)}
</View></View>

<Field label="Shop name *" value={draft.name} onChangeText={name => setDraft({...draft, name})}/>
              <Field label="Owner name" value={draft.owner} onChangeText={owner => setDraft({...draft, owner})}/>
              <Field label="Phone number" value={draft.phone} keyboardType="phone-pad" onChangeText={phone => setDraft({...draft, phone})}/>
              <View style={styles.fieldRow}><View style={{flex: 1}}><Field label="Latitude" value={draft.latitude} keyboardType="decimal-pad" onChangeText={latitude => setDraft({...draft, latitude})}/></View><View style={{flex: 1}}><Field label="Longitude" value={draft.longitude} keyboardType="decimal-pad" onChangeText={longitude => setDraft({...draft, longitude})}/></View></View>
              <Field label="Notes" value={draft.notes} onChangeText={notes => setDraft({...draft, notes})}/>
              <View style={styles.sheetActions}><ActionButton label="Cancel" kind="secondary" onPress={() => setAddVisible(false)}/><View style={{flex: 1}}/><ActionButton label={saving ? 'Saving…' : editingShopId === null ? 'Save shop' : 'Update shop'} onPress={createShop} icon={saving ? <ActivityIndicator size="small" color="#FFFFFF"/> : <Plus size={16} color="#FFFFFF"/>}/></View>
              {!businessStore.isAvailable && <Text style={styles.bridgeHint}>Native database bridge is not connected yet. Existing Kotlin storage will be linked before this screen replaces the current app.</Text>}
            </ScrollView>
          </View>
        </KeyboardAvoidingView>
      </Modal>

      <Modal visible={ledgerVisible} animationType="slide" transparent onRequestClose={() => setLedgerVisible(false)}>
        <KeyboardAvoidingView behavior={Platform.OS === 'ios' ? 'padding' : undefined} style={styles.modalRoot}>
          <Pressable style={styles.modalScrim} onPress={() => !ledgerSaving && setLedgerVisible(false)}/>
          <View style={styles.sheet}>
            <View style={styles.sheetHandle}/>
            <View style={styles.sheetHeader}><View><Text style={styles.sheetTitle}>{ledgerMode === 'SALE' ? 'Record sale' : 'Receive payment'}</Text><Text style={styles.sheetSub}>{selectedShop?.name}</Text></View><Pressable onPress={() => setLedgerVisible(false)} style={styles.closeButton}><X size={19} color={palette.ink}/></Pressable></View>
            <ScrollView keyboardShouldPersistTaps="handled">
              <Field label="Amount (PKR) *" value={ledgerDraft.amount} keyboardType="decimal-pad" onChangeText={amount => setLedgerDraft(current => ({...current, amount}))}/>
              {ledgerMode === 'SALE' && <View style={styles.fieldRow}><View style={{flex: 1}}><Field label="Quantity" value={ledgerDraft.quantity} keyboardType="decimal-pad" onChangeText={quantity => setLedgerDraft(current => ({...current, quantity}))}/></View><View style={{flex: 1}}><Field label="Unit price" value={ledgerDraft.unitPrice} keyboardType="decimal-pad" onChangeText={unitPrice => setLedgerDraft(current => ({...current, unitPrice}))}/></View></View>}
              <Field label="Note / reference" value={ledgerDraft.note} onChangeText={note => setLedgerDraft(current => ({...current, note}))}/>
              <View style={styles.sheetActions}><ActionButton label="Cancel" kind="secondary" onPress={() => setLedgerVisible(false)}/><View style={{flex: 1}}/><ActionButton label={ledgerSaving ? 'Saving…' : 'Save entry'} onPress={saveLedgerEntry}/></View>
            </ScrollView>
          </View>
        </KeyboardAvoidingView>
      </Modal>

      <Modal visible={detailVisible && selectedShop !== null} animationType="slide" transparent onRequestClose={() => setDetailVisible(false)}>
        <View style={styles.modalRoot}>
          <Pressable style={styles.modalScrim} onPress={() => setDetailVisible(false)}/>
          <View style={styles.sheet}>
            <View style={styles.sheetHandle}/>
            <View style={styles.sheetHeader}>
              <View style={{flex: 1}}>
                <Text style={styles.sheetTitle}>{selectedShop?.name || 'Shop details'}</Text>
                <Text style={styles.sheetSub}>{selectedShop?.owner || 'Business record'}</Text>
              </View>
              <Pressable onPress={() => setDetailVisible(false)} style={styles.closeButton}><X size={19} color={palette.ink}/></Pressable>
            </View>
            {selectedShop && <ScrollView keyboardShouldPersistTaps="handled">
              {selectedShop.photoPath ? <Image source={{uri: selectedShop.photoPath}} resizeMode="cover" style={{width: '100%', height: 156, borderRadius: 16, marginBottom: 10}}/> : null}
              <View style={styles.detailRow}><Text style={styles.fieldLabel}>Phone</Text><Text style={styles.detailValue}>{selectedShop.phone || 'Not added'}</Text></View>
              <View style={styles.detailRow}><Text style={styles.fieldLabel}>Location</Text><Text style={styles.detailValue}>{selectedShop.latitude.toFixed(5)}, {selectedShop.longitude.toFixed(5)}</Text></View>
              <View style={styles.detailRow}><Text style={styles.fieldLabel}>Total sales</Text><Text style={styles.detailValue}>{money(selectedShop.totalSales)}</Text></View>
              <View style={styles.detailRow}><Text style={styles.fieldLabel}>Received</Text><Text style={styles.detailValue}>{money(selectedShop.totalPaid)}</Text></View>
              <View style={styles.detailRow}><Text style={styles.fieldLabel}>Outstanding</Text><Text style={[styles.detailValue, {color: palette.amber}]}>{money(Math.max(0, selectedShop.totalSales - selectedShop.totalPaid))}</Text></View>
              <View style={{flexDirection: 'row', gap: 8, marginVertical: 12}}>
                <View style={{flex: 1}}><ActionButton label="Add sale" onPress={() => beginLedgerEntry('SALE')} /></View>
                <View style={{flex: 1}}><ActionButton label="Receive payment" kind="secondary" onPress={() => beginLedgerEntry('PAYMENT')} /></View>
              </View>
              <View style={styles.sectionHeader}><Text style={styles.sectionTitle}>Transaction history</Text><Text style={styles.sectionHint}>{selectedTransactions.length} entries</Text></View>
              {selectedTransactions.length === 0 ? <Text style={styles.shopMetaText}>Abhi koi sale ya payment record nahi.</Text> : selectedTransactions.map(transaction => (
                <View key={transaction.id} style={[styles.detailRow, {alignItems: 'flex-start'}]}>
                  <View style={{flex: 1}}><Text style={styles.shopName}>{transaction.type === 'SALE' ? 'Sale' : 'Payment received'}</Text><Text style={styles.shopMetaText}>{new Date(transaction.createdAt).toLocaleString()} {transaction.note ? '· ' + transaction.note : ''}</Text></View>
                  <Text style={[styles.detailValue, {color: transaction.type === 'SALE' ? palette.amber : palette.brand}]}>{transaction.type === 'SALE' ? '+' : '−'}{money(transaction.amount)}</Text>
                </View>
              ))}
              {!!selectedShop.notes && <View style={styles.detailRow}><Text style={styles.fieldLabel}>Notes</Text><Text style={styles.detailValue}>{selectedShop.notes}</Text></View>}
              <View style={styles.detailActions}>
                <ActionButton label="Directions" onPress={async () => {
                  try { await businessStore.navigate(selectedShop); }
                  catch (error) { Alert.alert('Navigation unavailable', error instanceof Error ? error.message : 'Navigation service open nahi hui.'); }
                }} icon={<Compass size={16} color="#FFFFFF"/>}/>
                <ActionButton label="Edit" kind="secondary" onPress={editSelectedShop}/>
                <ActionButton label="Delete" kind="danger" onPress={removeSelectedShop}/>
              </View>
            </ScrollView>}
          </View>
        </View>
      </Modal>
    </SafeAreaView>
  );
}

const styles = StyleSheet.create({
  safe: {flex: 1, backgroundColor: palette.canvas},
  darkSafe: {backgroundColor: palette.darkCanvas},
  header: {height: 62, paddingHorizontal: 20, flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between'},
  brandRow: {flexDirection: 'row', alignItems: 'center', gap: 10},
  brandMark: {width: 39, height: 39, borderRadius: 13, backgroundColor: palette.brand, alignItems: 'center', justifyContent: 'center'},
  brandName: {fontSize: 17, fontWeight: '800', color: palette.ink, letterSpacing: -0.4},
  brandSub: {fontSize: 9, fontWeight: '700', letterSpacing: 1.2, color: palette.muted, marginTop: 2},
  headerIcon: {width: 40, height: 40, borderRadius: 14, backgroundColor: palette.surface, alignItems: 'center', justifyContent: 'center', borderWidth: 1, borderColor: palette.line},
  pageHeading: {paddingHorizontal: 20, paddingTop: 12, paddingBottom: 16, flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center'},
  pageTitle: {fontSize: 25, fontWeight: '800', color: palette.ink, letterSpacing: -0.8},
  pageSub: {fontSize: 11, color: palette.muted, marginTop: 4},
  filterButton: {height: 40, width: 40, borderRadius: 14, backgroundColor: palette.brandSoft, alignItems: 'center', justifyContent: 'center'},
  content: {paddingHorizontal: 18, paddingBottom: 112},
  hero: {backgroundColor: palette.brandDark, borderRadius: 23, padding: 20, overflow: 'hidden', marginBottom: 22},
  heroTop: {flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between'},
  heroEyebrow: {fontSize: 9, fontWeight: '800', color: '#CDE8D7', letterSpacing: 1.2},
  livePill: {flexDirection: 'row', alignItems: 'center', gap: 6, backgroundColor: '#FFFFFF1C', paddingHorizontal: 9, paddingVertical: 6, borderRadius: 20},
  liveDot: {width: 6, height: 6, borderRadius: 4, backgroundColor: '#8BE0A9'},
  liveText: {fontSize: 8, fontWeight: '800', color: '#E3F5E9', letterSpacing: 0.7},
  heroTitle: {fontSize: 27, lineHeight: 33, fontWeight: '800', color: '#FFFFFF', letterSpacing: -0.8, marginTop: 22},
  heroCaption: {fontSize: 12, color: '#D1E9DA', marginTop: 8},
  heroFooter: {marginTop: 20, paddingTop: 13, borderTopWidth: 1, borderTopColor: '#FFFFFF30', flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center'},
  heroFooterText: {fontSize: 11, color: '#FFFFFF', fontWeight: '700'},
  sectionHeader: {flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', marginBottom: 11, marginTop: 5},
  sectionTitle: {fontSize: 15, fontWeight: '800', color: palette.ink},
  sectionHint: {fontSize: 10, color: palette.muted, fontWeight: '600'},
  statsGrid: {flexDirection: 'row', gap: 9, marginBottom: 22},
  statCard: {flex: 1, minHeight: 112, backgroundColor: palette.surface, borderWidth: 1, borderColor: palette.line, borderRadius: 17, padding: 11},
  statIcon: {width: 29, height: 29, borderRadius: 10, alignItems: 'center', justifyContent: 'center', marginBottom: 10},
  greenBg: {backgroundColor: '#E8F4ED'}, blueBg: {backgroundColor: '#EAF2F8'}, amberBg: {backgroundColor: '#FBF2E3'},
  statLabel: {fontSize: 9, color: palette.muted, fontWeight: '600'},
  statValue: {fontSize: 13, color: palette.ink, fontWeight: '800', marginTop: 4},
  searchBox: {height: 47, borderRadius: 14, borderWidth: 1, borderColor: palette.line, backgroundColor: palette.surface, paddingHorizontal: 13, flexDirection: 'row', alignItems: 'center', gap: 9, marginBottom: 14},
  searchInput: {flex: 1, color: palette.ink, fontSize: 12, paddingVertical: 0},
  shopCard: {backgroundColor: palette.surface, borderWidth: 1, borderColor: palette.line, borderRadius: 17, padding: 12, flexDirection: 'row', alignItems: 'center', gap: 11},
  productCard: {backgroundColor: palette.surface, borderWidth: 1, borderColor: palette.line, borderRadius: 17, padding: 12, marginBottom: 10},
  productMain: {flexDirection: 'row', alignItems: 'center', gap: 10},
  productActions: {flexDirection: 'row', justifyContent: 'flex-end', gap: 6, borderTopWidth: 1, borderTopColor: palette.line, marginTop: 11, paddingTop: 10},
  shopAvatar: {width: 43, height: 43, borderRadius: 14, backgroundColor: palette.brandSoft, alignItems: 'center', justifyContent: 'center'},
  shopInfo: {flex: 1, minWidth: 0},
  shopName: {fontSize: 13, fontWeight: '800', color: palette.ink},
  shopOwner: {fontSize: 10, color: palette.muted, marginTop: 3},
  shopMeta: {flexDirection: 'row', alignItems: 'center', gap: 4, marginTop: 6},
  shopMetaText: {fontSize: 9, color: palette.muted},
  shopRight: {alignItems: 'flex-end', gap: 2},
  dueLabel: {fontSize: 8, color: palette.muted, fontWeight: '600'},
  dueValue: {fontSize: 10, fontWeight: '800'},
  emptyCard: {backgroundColor: palette.surface, borderRadius: 20, borderWidth: 1, borderColor: palette.line, padding: 24, alignItems: 'center', marginTop: 4},
  emptyIcon: {width: 58, height: 58, borderRadius: 20, backgroundColor: palette.brandSoft, alignItems: 'center', justifyContent: 'center', marginBottom: 13},
  emptyTitle: {fontSize: 16, fontWeight: '800', color: palette.ink, textAlign: 'center'},
  emptyText: {fontSize: 11, lineHeight: 17, color: palette.muted, textAlign: 'center', marginTop: 7, marginBottom: 17, maxWidth: 270},
  footerNote: {flexDirection: 'row', gap: 7, alignItems: 'center', justifyContent: 'center', marginTop: 21, paddingHorizontal: 8},
  footerNoteText: {fontSize: 9, color: palette.muted},
  fab: {position: 'absolute', right: 20, bottom: 82, height: 49, borderRadius: 17, paddingHorizontal: 16, backgroundColor: palette.brand, flexDirection: 'row', alignItems: 'center', gap: 8, elevation: 5, shadowColor: '#000', shadowOpacity: 0.16, shadowRadius: 8, shadowOffset: {width: 0, height: 3}},
  fabText: {fontSize: 12, color: '#FFFFFF', fontWeight: '800'},
  bottomBar: {height: 68, position: 'absolute', left: 0, right: 0, bottom: 0, backgroundColor: palette.surface, borderTopWidth: 1, borderTopColor: palette.line, flexDirection: 'row', justifyContent: 'space-around', alignItems: 'center', paddingHorizontal: 8},
  tabItem: {flex: 1, alignItems: 'center', justifyContent: 'center', gap: 3},
  tabIconWrap: {width: 54, height: 30, borderRadius: 12, alignItems: 'center', justifyContent: 'center'},
  tabIconActive: {backgroundColor: palette.brandSoft},
  tabLabel: {fontSize: 9, color: palette.muted, fontWeight: '600'},
  tabLabelActive: {color: palette.brand, fontWeight: '800'},
  mapPlaceholder: {flex: 1, alignItems: 'center', justifyContent: 'center', padding: 28},
  mapPlaceholderIcon: {width: 72, height: 72, borderRadius: 24, backgroundColor: palette.brandSoft, alignItems: 'center', justifyContent: 'center', marginBottom: 18},
  settingsCard: {backgroundColor: palette.surface, borderWidth: 1, borderColor: palette.line, borderRadius: 17, padding: 14, flexDirection: 'row', alignItems: 'center', gap: 12, marginBottom: 10},
  backupActions: {gap: 9, marginTop: 10, marginBottom: 14},
  settingsIcon: {width: 42, height: 42, borderRadius: 14, backgroundColor: palette.brandSoft, alignItems: 'center', justifyContent: 'center'},
  settingsFoot: {textAlign: 'center', color: palette.muted, fontSize: 10, marginTop: 22},
  actionButton: {minHeight: 43, paddingHorizontal: 15, borderRadius: 13, flexDirection: 'row', alignItems: 'center', justifyContent: 'center', gap: 7},
  primary: {backgroundColor: palette.brand}, secondary: {backgroundColor: '#EFF4F0', borderWidth: 1, borderColor: '#E0E9E2'}, quiet: {backgroundColor: 'transparent'}, danger: {backgroundColor: palette.red},
  actionText: {fontSize: 11, fontWeight: '800', color: '#FFFFFF'},
  secondaryText: {color: palette.ink},
  pressed: {opacity: 0.82, transform: [{scale: 0.985}]},
  modalRoot: {flex: 1, justifyContent: 'flex-end'},
  modalScrim: {...StyleSheet.absoluteFillObject, backgroundColor: '#101B15A8'},
  sheet: {maxHeight: '91%', backgroundColor: palette.surface, borderTopLeftRadius: 25, borderTopRightRadius: 25, paddingHorizontal: 20, paddingTop: 10, paddingBottom: 26},
  sheetHandle: {width: 39, height: 4, borderRadius: 3, backgroundColor: '#D7DFD9', alignSelf: 'center', marginBottom: 17},
  sheetHeader: {flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center', marginBottom: 17},
  sheetTitle: {fontSize: 19, fontWeight: '800', color: palette.ink},
  sheetSub: {fontSize: 10, color: palette.muted, marginTop: 3},
  closeButton: {width: 36, height: 36, borderRadius: 12, backgroundColor: palette.canvas, alignItems: 'center', justifyContent: 'center'},
  fieldWrap: {marginBottom: 12},
  fieldLabel: {fontSize: 10, fontWeight: '700', color: palette.ink, marginBottom: 6},
  field: {height: 46, borderRadius: 12, borderWidth: 1, borderColor: palette.line, paddingHorizontal: 13, color: palette.ink, fontSize: 12, backgroundColor: '#FBFCFB'},
  fieldRow: {flexDirection: 'row', gap: 10},
  detailRow: {paddingVertical: 11, borderBottomWidth: 1, borderBottomColor: palette.line, gap: 4},
  detailValue: {fontSize: 12, fontWeight: '700', color: palette.ink},
  detailActions: {flexDirection: 'row', flexWrap: 'wrap', gap: 8, marginTop: 18},
  sheetActions: {flexDirection: 'row', alignItems: 'center', marginTop: 9, marginBottom: 10, gap: 9},
  bridgeHint: {fontSize: 10, lineHeight: 15, color: palette.amber, backgroundColor: '#FBF2E3', borderRadius: 10, padding: 10, marginTop: 4},
});
