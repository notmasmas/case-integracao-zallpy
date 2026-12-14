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

/** Um dia: total e o kWh de cada série (indexado por DailyGenerationSeries.key). */
export type DailyGenerationDay = {
  day: number;
  totalKwh: number;
  valuesKwh: Record<string, number>;
};

type DailyGenerationChartProps = {
  days: DailyGenerationDay[];
  /** Uma série = um projeto; mais de uma = "Todos", com barras empilhadas. */
  series: DailyGenerationSeries[];
  periodLabel: string;
};

type ChartRow = Record<string, number>;

const labeledDays = new Set([1, 5, 10, 15, 20, 25, 30]);
const STACK_ID = "projects";

// Eixo Y com 3 intervalos "redondos" que cabem o maior total do período.
// Com um projeto (máximo perto de 57 kWh) continua 0, 20, 40, 60.
function yAxisTicks(maxKwh: number): number[] {
  const step = Math.max(20, Math.ceil(maxKwh / 3 / 10) * 10);
  return [0, step, step * 2, step * 3];
}

function DailyGenerationChart({ days, series, periodLabel }: DailyGenerationChartProps) {
  const stacked = series.length > 1;
  const today = days[days.length - 1];
  const rows: ChartRow[] = days.map((day) => ({
    day: day.day,
    totalKwh: day.totalKwh,
    ...day.valuesKwh,
  }));
  const yTicks = yAxisTicks(Math.max(0, ...days.map((day) => day.totalKwh)));
  const legend = stacked
    ? series.map((item, index) => ({ label: item.label, color: projectColor(index) }))
    : [
        {
          label: `Geração simulada por dia · ${periodLabel}`,
          color: chartColors.lime,
        },
      ];

  return (
    <ChartCard
      title="Geração diária (kWh)"
      badge={today ? `Hoje: ${formatKwh(today.totalKwh)} kWh` : undefined}
      legend={legend}
    >
      <ResponsiveContainer width="100%" height={180}>
        <BarChart
          data={rows}
          barSize={12}
          margin={{ top: 8, right: 4, bottom: 0, left: 0 }}
          accessibilityLayer
        >
          <CartesianGrid vertical={false} stroke={chartColors.grid} />
          <XAxis
            dataKey="day"
            interval={0}
            axisLine={false}
            tickLine={false}
            tick={axisTick}
            tickMargin={12}
            tickFormatter={(day: number) =>
              labeledDays.has(day) ? String(day).padStart(2, "0") : ""
            }
          />
          <YAxis
            domain={[0, yTicks[yTicks.length - 1]]}
            ticks={yTicks}
            width={32}
            axisLine={false}
            tickLine={false}
            tick={axisTick}
          />
          <Tooltip
            cursor={{ fill: chartColors.grid, opacity: 0.6 }}
            labelFormatter={(day) => `Dia ${String(day).padStart(2, "0")}`}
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
              {days.map((entry, index) => (
                <Cell
                  key={entry.day}
                  fill={
                    index === days.length - 1 ? chartColors.green : chartColors.lime
                  }
                />
              ))}
            </Bar>
          )}
        </BarChart>
      </ResponsiveContainer>
    </ChartCard>
  );
}

export default DailyGenerationChart;
