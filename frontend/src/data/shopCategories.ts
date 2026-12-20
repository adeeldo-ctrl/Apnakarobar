export type ShopCategory = {id: string; label: string; emoji: string};
export const SHOP_CATEGORIES: ShopCategory[] = [
  {
    "id": "grocery",
    "label": "Grocery / Kiryana",
    "emoji": "🛒"
  },
  {
    "id": "supermarket",
    "label": "Supermarket",
    "emoji": "🏬"
  },
  {
    "id": "bakery",
    "label": "Bakery",
    "emoji": "🥐"
  },
  {
    "id": "sweets",
    "label": "Sweets & Mithai",
    "emoji": "🍬"
  },
  {
    "id": "restaurant",
    "label": "Restaurant",
    "emoji": "🍽️"
  },
  {
    "id": "cafe",
    "label": "Cafe / Tea Shop",
    "emoji": "☕"
  },
  {
    "id": "fast-food",
    "label": "Fast Food",
    "emoji": "🍔"
  },
  {
    "id": "fruit",
    "label": "Fruit Shop",
    "emoji": "🍎"
  },
  {
    "id": "vegetables",
    "label": "Vegetable Shop",
    "emoji": "🥦"
  },
  {
    "id": "meat",
    "label": "Meat Shop",
    "emoji": "🥩"
  },
  {
    "id": "fish",
    "label": "Fish Shop",
    "emoji": "🐟"
  },
  {
    "id": "dairy",
    "label": "Dairy / Milk Shop",
    "emoji": "🥛"
  },
  {
    "id": "medical",
    "label": "Pharmacy / Medical",
    "emoji": "💊"
  },
  {
    "id": "clinic",
    "label": "Clinic",
    "emoji": "🩺"
  },
  {
    "id": "mobile",
    "label": "Mobile Shop",
    "emoji": "📱"
  },
  {
    "id": "electronics",
    "label": "Electronics",
    "emoji": "🔌"
  },
  {
    "id": "computer",
    "label": "Computer Shop",
    "emoji": "💻"
  },
  {
    "id": "hardware",
    "label": "Hardware",
    "emoji": "🔧"
  },
  {
    "id": "paint",
    "label": "Paint Shop",
    "emoji": "🎨"
  },
  {
    "id": "auto-parts",
    "label": "Auto Parts",
    "emoji": "🚗"
  },
  {
    "id": "motorcycle",
    "label": "Motorcycle Shop",
    "emoji": "🏍️"
  },
  {
    "id": "tyres",
    "label": "Tyres & Batteries",
    "emoji": "🛞"
  },
  {
    "id": "petrol",
    "label": "Petrol Pump",
    "emoji": "⛽"
  },
  {
    "id": "clothing",
    "label": "Clothing / Garments",
    "emoji": "👕"
  },
  {
    "id": "shoes",
    "label": "Shoes",
    "emoji": "👟"
  },
  {
    "id": "cosmetics",
    "label": "Cosmetics",
    "emoji": "💄"
  },
  {
    "id": "jewellery",
    "label": "Jewellery",
    "emoji": "💍"
  },
  {
    "id": "optical",
    "label": "Optical / Eyewear",
    "emoji": "👓"
  },
  {
    "id": "books",
    "label": "Books & Stationery",
    "emoji": "📚"
  },
  {
    "id": "toys",
    "label": "Toys & Gifts",
    "emoji": "🧸"
  },
  {
    "id": "furniture",
    "label": "Furniture",
    "emoji": "🛋️"
  },
  {
    "id": "home",
    "label": "Home Appliances",
    "emoji": "🏠"
  },
  {
    "id": "plastic",
    "label": "Plastic Goods",
    "emoji": "🪣"
  },
  {
    "id": "crockery",
    "label": "Crockery",
    "emoji": "🍽️"
  },
  {
    "id": "construction",
    "label": "Building Material",
    "emoji": "🧱"
  },
  {
    "id": "sanitary",
    "label": "Sanitary / Plumbing",
    "emoji": "🚿"
  },
  {
    "id": "electric",
    "label": "Electrical Store",
    "emoji": "💡"
  },
  {
    "id": "agriculture",
    "label": "Agriculture / Seeds",
    "emoji": "🌱"
  },
  {
    "id": "feed",
    "label": "Animal Feed",
    "emoji": "🐄"
  },
  {
    "id": "florist",
    "label": "Flowers",
    "emoji": "💐"
  },
  {
    "id": "tailor",
    "label": "Tailor",
    "emoji": "🧵"
  },
  {
    "id": "laundry",
    "label": "Laundry",
    "emoji": "🧺"
  },
  {
    "id": "salon",
    "label": "Salon / Barber",
    "emoji": "✂️"
  },
  {
    "id": "gym",
    "label": "Gym / Fitness",
    "emoji": "🏋️"
  },
  {
    "id": "photography",
    "label": "Photography",
    "emoji": "📷"
  },
  {
    "id": "printing",
    "label": "Printing / Xerox",
    "emoji": "🖨️"
  },
  {
    "id": "courier",
    "label": "Courier / Cargo",
    "emoji": "📦"
  },
  {
    "id": "travel",
    "label": "Travel Agency",
    "emoji": "✈️"
  },
  {
    "id": "gift",
    "label": "Gift Shop",
    "emoji": "🎁"
  },
  {
    "id": "other",
    "label": "Other Business",
    "emoji": "🏪"
  }
];
export const getShopCategory = (id?: string) => SHOP_CATEGORIES.find(item => item.id === id) ?? SHOP_CATEGORIES[49];
