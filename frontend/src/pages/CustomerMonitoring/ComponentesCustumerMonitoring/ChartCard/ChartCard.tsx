import { useId, type ReactNode } from "react";
import { Box, Flex, Text } from "@chakra-ui/react";
import styles from "./ChartCard.module.css";

export type ChartLegendItem = {
  label: string;
  color: string;
};

type ChartCardProps = {
  title: string;
  badge?: ReactNode;
  legend: ChartLegendItem[];
  children: ReactNode;
};

function ChartCard({ title, badge, legend, children }: ChartCardProps) {
  const titleId = useId();

  return (
    <Box as="section" aria-labelledby={titleId} className={styles.card}>
      <Flex className={styles.header}>
        <Text as="h2" id={titleId} className={styles.title}>
          {title}
        </Text>
        {badge ? (
          <Text as="span" className={styles.badge}>
            {badge}
          </Text>
        ) : null}
      </Flex>

      <Box className={styles.chart}>{children}</Box>

      <Flex as="ul" className={styles.legend}>
        {legend.map((item) => (
          <Flex as="li" key={item.label} className={styles.legendItem}>
            <Box
              aria-hidden="true"
              className={styles.legendSwatch}
              bg={item.color}
            />
            {item.label}
          </Flex>
        ))}
      </Flex>
    </Box>
  );
}

export default ChartCard;
