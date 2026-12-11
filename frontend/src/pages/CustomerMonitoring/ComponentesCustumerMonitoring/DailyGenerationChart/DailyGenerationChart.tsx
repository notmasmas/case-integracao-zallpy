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
import type { DailyGeneration } from "../../customerMonitoring.mock";
import ChartCard from "../ChartCard/ChartCard";
import { axisTick, chartColors, formatKwh } from "../chartTheme";

type DailyGenerationChartProps = {
  days: DailyGeneration[];
  periodLabel: string;
};

const labeledDays = new Set([1, 5, 10, 15, 20, 25, 30]);
const yTicks = [0, 20, 40, 60];

function DailyGenerationChart({ days, periodLabel }: DailyGenerationChartProps) {
  const today = days[days.length - 1];

  return (
    <ChartCard
      title="Geração diária (kWh)"
      badge={today ? `Hoje: ${formatKwh(today.kwh)} kWh` : undefined}
      legend={[
        {
          label: `Geração simulada por dia · ${periodLabel}`,
          color: chartColors.lime,
        },
      ]}
    >
      <ResponsiveContainer width="100%" height={180}>
        <BarChart
          data={days}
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
            domain={[0, 60]}
            ticks={yTicks}
            width={32}
            axisLine={false}
            tickLine={false}
            tick={axisTick}
          />
          <Tooltip
            cursor={{ fill: chartColors.grid, opacity: 0.6 }}
            labelFormatter={(day) => `Dia ${String(day).padStart(2, "0")}`}
            formatter={(value) => [`${formatKwh(Number(value))} kWh`, "Geração"]}
          />
          <Bar dataKey="kwh" radius={3} isAnimationActive={false}>
            {days.map((entry, index) => (
              <Cell
                key={entry.day}
                fill={
                  index === days.length - 1 ? chartColors.green : chartColors.lime
                }
              />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </ChartCard>
  );
}

export default DailyGenerationChart;
