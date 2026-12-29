# Episode #1 Primary-Source Fact Sheet — *The Invisible Glass Monopoly Inside Every AI Data Center*

**Channel:** *The Bottleneck Ledger* (Channel 1 — Reference-Based Model)  
**Verified Date:** 2026-12-29  
**Strict Sourcing Rule:** Every numerical claim, date, corporate milestone, and physics figure in the script must map to a verified source below.

## A. Nittobo (Nitto Boseki Co., Ltd.) & Low-CTE T-Glass Cloth
1. **Company Origins:** Silk spinning & textile roots in Fukushima Prefecture / Koriyama, Japan (1898–1920s); formally became **Nitto Boseki Co., Ltd.** in **1923**. *(Source: nittobo.co.jp corporate history)*
2. **Glass Fiber Pioneer:** Achieved industrial glass fiber production in **1938**. *(Source: nittobo.co.jp)*
3. **Electronic Glass Milestones:** Entered PCB glass fabrics (~**1969**); launched **T-glass** in **1984** and **NE-glass** in **1998**. *(Source: nittobo.co.jp)*
4. **Market Share Chokepoint:** Estimated **~90% global market share in T-glass** and **60–70% in NER-glass** used inside high-end ABF IC package substrates and AI server PCBs. *(Sources: TrendForce, Yole Group, Fusion Worldwide)*
5. **Physics Role:** High-silica/alumina T-glass cloth provides ultra-low **Coefficient of Thermal Expansion (CTE)**, high modulus, and low dielectric constant/loss (**low-Dk**), acting as the mechanical skeleton preventing massive multi-chip AI packages (e.g., NVIDIA Blackwell / Rubin architectures) from warping under intense thermal cycling.
6. **2025–2027 Crunch:** Output heavily booked (with leading GPU makers locking in capacity ahead of mobile/cloud competitors). **~¥15 billion** Fukushima expansion announced, plus Taiwan lines; meaningful new capacity **not expected until mid-2027** due to specialty furnace complexity and strict semiconductor qualification cycles. *(Sources: TrendForce, Yole Group, Tom's Hardware, PublicNow)*
7. **Alternative Challengers:** **Nan Ya Plastics** (Formosa Plastics subsidiary), **Taiwan Glass**, and **Unitika** are actively working on competing low-Dk/low-CTE yarns, facing strict qualification & yield hurdles.
8. **Next-Gen Roadmap:** Next-gen T-glass targeting roughly **~30% lower CTE** compared to legacy grades. *(Source: TrendForce / BigGo)*

## B. Corning, Silica Preforms & The \$6B AI Optical Boom
1. **1970 Breakthrough:** Corning scientists **Robert Maurer, Donald Keck, and Peter Schultz** invented the first low-loss optical fiber capable of long-distance light transmission. *(Source: Fortune / Corning history)*
2. **Manufacturing Moat:** Proprietary **Outside Vapor Deposition (OVD)** produces ultra-pure cylindrical **glass preforms** drawn in towering furnaces into hair-thin strands (**SMF-28** single-mode fiber became the global telecom standard).
3. **East-West Traffic Shift:** Traditional cloud traffic was "north-south" (user-to-server). AI training/inference clusters link tens of thousands of GPUs with extreme **east-west** optical density.
4. **January 2026 Milestone:** **Meta Platforms and Corning** announced a multiyear agreement worth **up to \$6 billion** through the end of the decade for optical fiber, cable, and connectivity solutions, anchoring a **15–20% expansion** at Corning's **Hickory, North Carolina** optical cable plant. *(Sources: Corning press release, Fortune, Fierce Network)*

## C. Solid Silica Physics Limit & Hollow-Core Fiber (DNANF)
1. **Solid Silica Floor:** Standard single-mode solid silica fiber approaches a physical Rayleigh-scattering floor of **~0.14 dB/km** at `1,550 nm`. *(Source: Network World / Microsoft Research)*
2. **Speed of Light Penalty:** Solid glass has refractive index `n ≈ 1.45`, slowing light to ~`207,000 km/s` (**~5.0 μs/km** propagation delay).
3. **Lumenisity Acquisition & Breakthrough:** Microsoft acquired University of Southampton spin-out **Lumenisity** (early commercial HCF operated around **~2.5 dB/km**). Microsoft Research & Azure Fiber demonstrated **Double Nested Antiresonant Nodeless Fiber (DNANF)** achieving **0.091 dB/km at 1,550 nm** (staying below `0.2 dB/km` across `66 THz`, and `<0.1 dB/km` across `18 THz`). *(Sources: Microsoft Research, arXiv, Network World)*
4. **Latency Advantage:** Light travels **~30–47% faster** in air-core HCF than solid glass (~**3.3–3.5 μs/km**), reducing latency by **~33%** (**>1.5 ms saved per 1,000 km**). *(Sources: Fiber Infrastructure, Microsoft Research)*
5. **Industrial Scale-Up:** Microsoft partnered with **Corning** and **Heraeus Covantics** to scale DNANF manufacturing for live Azure/AI network corridors. *(Source: Microsoft Research)*
