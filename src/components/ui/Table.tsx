import React from 'react';
import clsx from 'clsx';
import styles from './Table.module.css';

export const Table: React.FC<React.TableHTMLAttributes<HTMLTableElement>> = ({ className, ...props }) => (
  <div className={styles.tableContainer}>
    <table className={clsx(styles.table, className)} {...props} />
  </div>
);

export const Thead: React.FC<React.HTMLAttributes<HTMLTableSectionElement>> = (props) => (
  <thead className={styles.thead} {...props} />
);

export const Tbody: React.FC<React.HTMLAttributes<HTMLTableSectionElement>> = (props) => (
  <tbody className={styles.tbody} {...props} />
);

export const Tr: React.FC<React.HTMLAttributes<HTMLTableRowElement>> = ({ className, ...props }) => (
  <tr className={clsx(styles.tr, className)} {...props} />
);

export const Th: React.FC<React.ThHTMLAttributes<HTMLTableCellElement>> = ({ className, ...props }) => (
  <th className={clsx(styles.th, className)} {...props} />
);

export const Td: React.FC<React.TdHTMLAttributes<HTMLTableCellElement>> = ({ className, ...props }) => (
  <td className={clsx(styles.td, className)} {...props} />
);
