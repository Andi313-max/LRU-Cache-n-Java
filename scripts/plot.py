"""Draws results/hit-ratio.png and results/time.png from results/summary.csv."""
import csv
from math import ceil
from pathlib import Path

import matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from matplotlib.ticker import FuncFormatter, NullLocator

RESULTS = Path(__file__).resolve().parent.parent / "results"
WORKLOADS = {"zipf": "Zipf (s = 1,0)", "uniform": "Uniform", "scan": "Skanim sekuencial"}
COLORS = {"LRUCache": "#257de0", "LinkedHashMap": "#f47230", "FIFO": "#00b894"}
INK, MUTED, GRID = "#191919", "#666666", "#e4e4e4"

plt.rcParams.update({"font.family": ["Segoe UI", "DejaVu Sans"], "font.size": 10,
                     "text.color": INK, "axes.labelcolor": MUTED,
                     "xtick.color": MUTED, "ytick.color": MUTED})

with open(RESULTS / "summary.csv", newline="", encoding="utf-8") as file:
    rows = list(csv.DictReader(file))


def draw(column, scale, series, title, ylabel, top, filename):
    fig, axes = plt.subplots(1, 3, figsize=(10, 3.9), sharey=True)
    for ax, (workload, name) in zip(axes, WORKLOADS.items()):
        for variant, (label, width, size) in series.items():
            points = [(int(r["capacity"]), float(r[column]) * scale) for r in rows
                      if r["workload"] == workload and r["variant"] == variant]
            ax.plot(*zip(*points), color=COLORS[variant], label=label, linewidth=width,
                    marker="o", markersize=size, markeredgecolor="white", markeredgewidth=1.2,
                    solid_capstyle="round", clip_on=False, zorder=3)
        ax.set_title(name, fontsize=11, loc="left", color=INK)
        ax.set_xscale("log")
        capacities = sorted({int(r["capacity"]) for r in rows})
        ax.set_xticks(capacities, [f"{c:,}".replace(",", " ") for c in capacities])
        ax.xaxis.set_minor_locator(NullLocator())
        ax.tick_params(length=0, pad=8)
        ax.set_xlabel("Kapaciteti (hyrje)")
        ax.set_ylim(0, top)
        ax.grid(axis="y", color=GRID, linewidth=0.8)
        ax.spines[["top", "right", "left"]].set_visible(False)
        ax.spines["bottom"].set_color(GRID)
    axes[0].set_ylabel(ylabel)
    axes[0].yaxis.set_major_formatter(FuncFormatter(lambda value, _: f"{value:.0f}"))
    fig.suptitle(title, x=0.01, ha="left", fontsize=13, fontweight="bold")
    fig.legend(*axes[0].get_legend_handles_labels(), loc="upper left", bbox_to_anchor=(0, 0.93),
               ncols=3, frameon=False)
    fig.tight_layout(rect=(0, 0, 1, 0.89), w_pad=2.5)
    fig.savefig(RESULTS / filename, dpi=180)
    plt.close(fig)


# Both LRU variants have identical hit ratios, so one line stands for both.
draw("hit_ratio", 100,
     {"LRUCache": ("LRU (LRUCache = LinkedHashMap)", 4, 10), "FIFO": ("FIFO", 2, 7)},
     "Hit ratio sipas kapacitetit", "Hit ratio (%)", 100, "hit-ratio.png")
time_top = max(25, 25 * ceil(max(float(row["median_ns"]) for row in rows) * 1.05 / 25))
draw("median_ns", 1,
     {"LRUCache": ("LRUCache", 2, 8), "LinkedHashMap": ("LinkedHashMap", 2, 8), "FIFO": ("FIFO", 2, 8)},
     "Koha mediane për kërkesë", "ns për kërkesë", time_top, "time.png")
