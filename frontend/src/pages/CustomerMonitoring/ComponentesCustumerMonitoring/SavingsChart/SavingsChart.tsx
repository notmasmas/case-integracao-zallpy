import { Flex, Text } from "@chakra-ui/react";
import { LuChartColumn } from "react-icons/lu";
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from "recharts";
import ChartCard from "../ChartCard/ChartCard";
import { axisTick, chartColors, projectColor } from "../chartTheme";
import { bucketLabels, type EnergyUnit } from "../MonitoringCharts/generationPoints";
import { formatBrl } from "../SavingsGeneratedCard/savingsCardModel";
import {
  SAVINGS_CHART_TITLE,
  type SavingsChartRow,
  type SavingsChartSeries,
} from "./savingsChartData";
import styles from "./SavingsChart.module.css";

type SavingsChartProps = {
  rows: SavingsChartRow[];
  /** Uma série = um projeto; mais de uma = "Todos", com barras empilhadas. */
  series: SavingsChartSeries[];
  /** Tamanho de cada barra (hora, dia ou mês), conforme o filtro de período. */
  unit: EnergyUnit;
  /** Texto da legenda quando há um único projeto. */
  legendLabel: string;
  /** Rótulo do selo com o valor da última barra, ex. "Hoje". */
  currentLabel: string;
};

const STACK_ID = "projects";
const ROW_HEIGHT = 20;

function SavingsChart({ rows, series, unit, legendLabel, currentLabel }: SavingsChartProps) {
  const stacked = series.length > 1;
  const legend = stacked
    ? series.map((item, index) => ({ label: item.label, color: projectColor(index) }))
    : [{ label: legendLabel, color: chartColors.lime }];
  const hasData = rows.some((row) => row.totalBrl > 0);
  const labelsByKey = new Map(rows.map((row) => [row.key, bucketLabels(row.key, unit)]));
  const data = rows.map((row) => ({ key: row.key, ...row.valuesBrl }));
  const current = rows[rows.length - 1];

  return (
    <ChartCard
      title={SAVINGS_CHART_TITLE}
      badge={current && hasData ? `${currentLabel}: ${formatBrl(current.totalBrl)}` : undefined}
      legend={legend}
    >
      {hasData ? (
        <ResponsiveContainer width="100%" height={rows.length * ROW_HEIGHT + 32}>
          <BarChart
            data={data}
            layout="vertical"
            maxBarSize={12}
            margin={{ top: 0, right: 8, bottom: 0, left: 0 }}
            accessibilityLayer
          >
            <CartesianGrid horizontal={false} stroke={chartColors.grid} />
            <XAxis
              type="number"
              axisLine={false}
              tickLine={false}
              tick={axisTick}
              tickFormatter={(value: number) =>
                value.toLocaleString("pt-BR", { maximumFractionDigits: 2 })
              }
            />
            <YAxis
              type="category"
              dataKey="key"
              width="auto"
              interval={0}
              axisLine={false}
              tickLine={false}
              tick={axisTick}
              tickFormatter={(key: string) => labelsByKey.get(key)?.short ?? ""}
            />
            <Tooltip
              cursor={{ fill: chartColors.grid, opacity: 0.6 }}
              labelFormatter={(key) => labelsByKey.get(String(key))?.full ?? ""}
              formatter={(value, name) => [formatBrl(Number(value)), name]}
            />
            {stacked ? (
              series.map((item, index) => (
                <Bar
                  key={item.key}
                  dataKey={item.key}
                  name={item.label}
                  stackId={STACK_ID}
                  fill={projectColor(index)}
                  // Separador entre os segmentos de cada barra.
                  stroke={chartColors.segmentSeparator}
                  strokeWidth={1}
                  radius={index === series.length - 1 ? [0, 3, 3, 0] : 0}
                  isAnimationActive={false}
                />
              ))
            ) : (
              <Bar
                dataKey={series[0]?.key ?? "totalBrl"}
                name="Economia"
                radius={3}
                isAnimationActive={false}
              >
                {rows.map((row, index) => (
                  <Cell
                    key={row.key}
                    fill={index === rows.length - 1 ? chartColors.green : chartColors.lime}
                  />
                ))}
              </Bar>
            )}
          </BarChart>
        </ResponsiveContainer>
      ) : (
        <Flex className={styles.state}>
          <LuChartColumn aria-hidden="true" className={styles.stateIcon} />
          <Text className={styles.stateTitle}>Sem dados neste período</Text>
          <Text className={styles.stateText}>
            A economia aparecerá quando houver dados de geração neste período.
          </Text>
        </Flex>
      )}
    </ChartCard>
  );
}

export default SavingsChart;
