import React from 'react';
import Svg, {Circle, Line, Path, Polyline, Rect} from 'react-native-svg';

type IconProps = {size?: number; color?: string; strokeWidth?: number};
type IconName =
  | 'arrow-down-left' | 'arrow-up-right' | 'bell' | 'chevron-right'
  | 'circle-help' | 'compass' | 'download' | 'layout-dashboard' | 'map-pin'
  | 'moon' | 'plus' | 'search' | 'settings' | 'store' | 'sun'
  | 'wallet' | 'x';

function Icon({name, size = 20, color = '#78857D', strokeWidth = 1.8}: IconProps & {name: IconName}) {
  const common = {stroke: color, strokeWidth, strokeLinecap: 'round' as const, strokeLinejoin: 'round' as const, fill: 'none'};
  let drawing: React.ReactNode;
  switch (name) {
    case 'arrow-down-left': drawing = <><Path d="M17 7 7 17"/><Path d="M17 17H7V7"/></>; break;
    case 'arrow-up-right': drawing = <><Path d="M7 17 17 7"/><Path d="M7 7h10v10"/></>; break;
    case 'bell': drawing = <><Path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9"/><Path d="M10 21h4"/></>; break;
    case 'chevron-right': drawing = <Path d="m9 18 6-6-6-6"/>; break;
    case 'download': drawing = <><Path d="M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4"/><Path d="m7 10 5 5 5-5"/><Path d="M12 15V3"/></>; break;
    case 'circle-help': drawing = <><Circle cx="12" cy="12" r="9"/><Path d="M9.6 9a2.5 2.5 0 1 1 4.2 1.8c-1.1 1-1.8 1.2-1.8 2.7"/><Path d="M12 17h.01"/></>; break;
    case 'compass': drawing = <><Circle cx="12" cy="12" r="9"/><Path d="m15.5 8.5-2.2 4.8-4.8 2.2 2.2-4.8z"/></>; break;
    case 'layout-dashboard': drawing = <><Rect x="3" y="3" width="8" height="8" rx="1.5"/><Rect x="13" y="3" width="8" height="5" rx="1.5"/><Rect x="13" y="10" width="8" height="11" rx="1.5"/><Rect x="3" y="13" width="8" height="8" rx="1.5"/></>; break;
    case 'map-pin': drawing = <><Path d="M20 10c0 5-8 11-8 11S4 15 4 10a8 8 0 1 1 16 0Z"/><Circle cx="12" cy="10" r="2.5"/></>; break;
    case 'moon': drawing = <Path d="M20.5 14A8.5 8.5 0 0 1 10 3.5 8.5 8.5 0 1 0 20.5 14Z"/>; break;
    case 'plus': drawing = <><Path d="M12 5v14"/><Path d="M5 12h14"/></>; break;
    case 'search': drawing = <><Circle cx="10.8" cy="10.8" r="6.8"/><Path d="m16 16 5 5"/></>; break;
    case 'settings': drawing = <><Circle cx="12" cy="12" r="3"/><Path d="m19.4 15 .1.1 1.4 1.1-1.4 2.4-1.7-.6a8 8 0 0 1-1.7 1l-.3 1.8h-2.8l-.3-1.8a8 8 0 0 1-1.7-1l-1.7.6-1.4-2.4 1.4-1.1a7 7 0 0 1 0-2l-1.4-1.1 1.4-2.4 1.7.6a8 8 0 0 1 1.7-1l.3-1.8h2.8l.3 1.8a8 8 0 0 1 1.7 1l1.7-.6 1.4 2.4-1.4 1.1a7 7 0 0 1 0 2Z"/></>; break;
    case 'store': drawing = <><Path d="M3 10v10h18V10"/><Path d="M2 10 4 4h16l2 6"/><Path d="M2 10a3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 6 0 3 3 0 0 0 2 0"/><Path d="M9 20v-6h6v6"/></>; break;
    case 'sun': drawing = <><Circle cx="12" cy="12" r="4"/><Path d="M12 2v2m0 16v2M4.9 4.9l1.4 1.4m11.4 11.4 1.4 1.4M2 12h2m16 0h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></>; break;
    case 'wallet': drawing = <><Path d="M4 6.5h15a2 2 0 0 1 2 2V19H5a2 2 0 0 1-2-2V6a3 3 0 0 1 3-3h12"/><Path d="M21 11h-5a2 2 0 0 0 0 4h5"/><Path d="M16 13h.01"/></>; break;
    case 'x': drawing = <><Path d="m18 6-12 12"/><Path d="m6 6 12 12"/></>; break;
  }
  return <Svg width={size} height={size} viewBox="0 0 24 24" {...common}>{drawing}</Svg>;
}

const makeIcon = (name: IconName) => (props: IconProps) => <Icon name={name} {...props}/>;
export const ArrowDownLeft = makeIcon('arrow-down-left');
export const ArrowUpRight = makeIcon('arrow-up-right');
export const Bell = makeIcon('bell');
export const ChevronRight = makeIcon('chevron-right');
export const CircleHelp = makeIcon('circle-help');
export const Compass = makeIcon('compass');
export const Download = makeIcon('download');
export const LayoutDashboard = makeIcon('layout-dashboard');
export const MapPin = makeIcon('map-pin');
export const Moon = makeIcon('moon');
export const Plus = makeIcon('plus');
export const Search = makeIcon('search');
export const Settings = makeIcon('settings');
export const Store = makeIcon('store');
export const Sun = makeIcon('sun');
export const Wallet = makeIcon('wallet');
export const X = makeIcon('x');
