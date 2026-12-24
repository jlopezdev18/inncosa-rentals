import styles from './equipment-code.module.css';

/** A machine's code shown as its inventory plate, the same everywhere a machine appears. */
export function EquipmentCode({ code, size = 'md' }: { code: string; size?: 'sm' | 'md' | 'lg' }) {
  const sizeClass = size === 'md' ? '' : ` ${styles[size]}`;
  return <span className={`${styles.plate}${sizeClass}`}>{code}</span>;
}
