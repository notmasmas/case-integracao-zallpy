import { Text } from "@chakra-ui/react";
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
import {
  axisTick,
  chartColors,
  formatKwh,
  projectColor,
} from "../chartTheme";

/** Uma série do gráfico: um projeto. */
export type DailyGenerationSeries = {
  key: string;
  label: string;
};

/** Uma barra: um intervalo da série da API (hora, semana ou mês). */
export type GenerationPoint = {
  /** Identificador estável do intervalo (o label da API, ex. "2026-12-14T10:00:00"). */
  key: string;
  /** Texto do eixo X; vazio para não poluir o eixo. */
  axisLabel: string;
  /** Texto do tooltip, ex. "14/12 · 10h às 11h". */
  tooltipLabel: string;
  totalKwh: number;
  /** kWh de cada série, indexado por DailyGenerationSeries.key. */
  valuesKwh: Record<string, number>;
};

type DailyGenerationChartProps = {
  title: string;
  points: GenerationPoint[];
  /** Uma série = um projeto; mais de uma = "Todos", com barras empilhadas. */
  series: DailyGenerationSeries[];
  /** Texto da legenda quando há um único projeto. */
  legendLabel: string;
  /** Rótulo do selo com o valor do intervalo atual, ex. "Última hora". */
  currentLabel: string;
};

type ChartRow = Record<string, number | string>;

const STACK_ID = "projects";

// Passo "redondo" (1, 2 ou 5 × 10^n) para o eixo Y caber o maior valor em 3 intervalos.
function niceStep(rawStep: number): number {
  if (rawStep <= 0) {
    return 1;
  }
  const magnitude = 10 ** Math.floor(Math.log10(rawStep));
  const normalized = rawStep / magnitude;
  const multiplier = normalized <= 1 ? 1 : normalized <= 2 ? 2 : normalized <= 5 ? 5 : 10;
  return multiplier * magnitude;
}

function yAxisTicks(maxKwh: number): number[] {
  const step = niceStep(maxKwh / 3);
  return [0, step, step * 2, step * 3];
}

function DailyGenerationChart({
  title,
  points,
  series,
  legendLabel,
  currentLabel,
}: DailyGenerationChartProps) {
  const stacked = series.length > 1;
  const current = points[points.length - 1];
  const pointsByKey = new Map(points.map((point) => [point.key, point]));
  const rows: ChartRow[] = points.map((point) => ({
    key: point.key,
    totalKwh: point.totalKwh,
    ...point.valuesKwh,
  }));
  const yTicks = yAxisTicks(Math.max(0, ...points.map((point) => point.totalKwh)));
  const legend = stacked
    ? series.map((item, index) => ({ label: item.label, color: projectColor(index) }))
    : [{ label: legendLabel, color: chartColors.lime }];

  return (
    <ChartCard
      title={title}
      badge={current ? `${currentLabel}: ${formatKwh(current.totalKwh)} kWh` : undefined}
      legend={legend}
    >
      {points.length === 0 ? (
        <Text color={chartColors.axisText} fontSize="sm" paddingBlock="64px" textAlign="center">
          Sem leituras de geração neste período.
        </Text>
      ) : (
        <ResponsiveContainer width="100%" height={180}>
          <BarChart
            data={rows}
            // Até 12px; afina sozinha quando há muitas barras (30 dias) em telas estreitas.
            maxBarSize={12}
            margin={{ top: 8, right: 4, bottom: 0, left: 0 }}
            accessibilityLayer
          >
            <CartesianGrid vertical={false} stroke={chartColors.grid} />
            <XAxis
              dataKey="key"
              interval={0}
              axisLine={false}
              tickLine={false}
              tick={axisTick}
              tickMargin={12}
              tickFormatter={(key: string) => pointsByKey.get(key)?.axisLabel ?? ""}
            />
            <YAxis
              domain={[0, yTicks[yTicks.length - 1]]}
              ticks={yTicks}
              width={40}
              axisLine={false}
              tickLine={false}
              tick={axisTick}
              tickFormatter={(value: number) => value.toLocaleString("pt-BR")}
            />
            <Tooltip
              cursor={{ fill: chartColors.grid, opacity: 0.6 }}
              labelFormatter={(key) => pointsByKey.get(String(key))?.tooltipLabel ?? ""}
              formatter={(value, name) => [`${formatKwh(Number(value))} kWh`, name]}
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
                  radius={index === series.length - 1 ? [3, 3, 0, 0] : 0}
                  isAnimationActive={false}
                />
              ))
            ) : (
              <Bar
                dataKey={series[0]?.key ?? "totalKwh"}
                name="Geração"
                radius={3}
                isAnimationActive={false}
              >
                {points.map((point, index) => (
                  <Cell
                    key={point.key}
                    fill={
                      index === points.length - 1 ? chartColors.green : chartColors.lime
                    }
                  />
                ))}
              </Bar>
            )}
          </BarChart>
        </ResponsiveContainer>
      )}
    </ChartCard>
  );
}

export default DailyGenerationChart;
