# Company Filings Assistant

A Java command-line chat app that answers questions about public companies using their SEC annual reports (10-Ks), and cites the company, year, and section behind every answer.


## How it works
This app uses retrieval-augmented generation (RAG): find the right passages first, then have the model answer only from them.

1. **DocumentLoader** reads each 10-K (HTML) with jsoup, keeps three sections (Item 1 Business, Item 1A Risk Factors, Item 7 Management's Discussion), and splits them into ~200-word passages that end at sentence breaks. Each passage is labeled with its company, year, and section.
2. **PassageFinder** scores passages against the question with TF-IDF: words that are rare across all passages count more than common ones. It only searches the company the question is about.
3. **ClaudeClient** sends the question and the top 5 passages to Claude (Haiku) through the Anthropic Java SDK, with rules: answer only from the passages, cite each fact, and say "I don't know" if the answer isn't there.
4. **ChatApp** runs the chat loop and keeps recent conversation history, so follow-up questions like "What about Tesla?" work.

## What went wrong and what I changed
- **Finding sections:** Every 10-K lists its sections twice, once in the table of contents and once for real. Taking the last match worked for Robinhood and Adobe but failed for Tesla and Nike, which mention their own sections inside paragraphs. I noticed real headings are in ALL CAPS, so the loader searches for those first and falls back to ignoring case.
- **Passages cut mid-sentence:** Splitting at exactly 200 words cut sentences in half, and the model said so. Passages now end at sentence breaks and overlap by one sentence.
- **Mixing up companies:** All 10-Ks use similar language, so an Adobe question could pull in another company's passages. The finder now only searches the company named in the question (or the one from the previous question for follow-ups).
- **Wrong passages after adding more companies:** With four companies loaded, the company name itself became a "rare" word and pushed generic Business passages to the top of AI-risk questions. Removing company names from scoring, and treating "risk" and "risks" as the same word, moved the Risk Factors passages to the top.

## Known limits and next steps
- Keyword search misses synonyms (for example, "AI" vs. "autonomous driving"). Next: match by meaning using embeddings.
- Build an accuracy test: a fixed set of questions with known answers, scored for whether the right passage was found and whether the answer was correct.

## How to run
1. Java 21 and Maven.
2. Set the environment variable `ANTHROPIC_API_KEY` to your Claude API key.
3. Download these filings, choose "Webpage, HTML only," and save them in a `filings/` folder with these names:
   - `robinhood-2025.html`: [Robinhood 10-K, fiscal 2025](https://www.sec.gov/Archives/edgar/data/1783879/000178387926000023/)
   - `adobe-2025.html`: [Adobe 10-K, fiscal 2025](https://www.sec.gov/Archives/edgar/data/796343/000079634326000003/adbe-20251128.htm)
   - `tesla-2025.html`: [Tesla 10-K, fiscal 2025](https://www.sec.gov/Archives/edgar/data/1318605/000162828026003952/tsla-20251231.htm)
   - `nike-2026.html`: [Nike 10-K, fiscal 2026](https://www.sec.gov/Archives/edgar/data/0000320187/000032018726000088/nke-20260531.htm)
   - 
4. Run `ChatApp`.

The filings aren't included in this repository because they belong to the companies and the SEC.

This app explains what the filings say. It does not give investment advice.

Built with Java, Maven, jsoup, the Anthropic Java SDK, and Claude as an assistant

## Example

Ask about the annual reports of Robinhood, Adobe, Tesla, or Nike. Type quit to stop.

You: What does Adobe say about risks from AI?

Claude: According to Adobe's 2025 Item 1A. Risk Factors, the company identifies several categories of AI-related risk:

**Reputational harm, liability, and costs from AI use.** Adobe says social, ethical, and operational issues involving AI, including generative AI and agentic AI, may result in reputational harm, liability, and additional costs. If its AI development, deployment, content labeling, or governance is ineffective or inadequate, it may lead to incidents that impair public acceptance of AI, cause harm to individuals, customers, or society, or result in solutions that don't work as intended or produce unexpected outcomes (Adobe, 2025, Item 1A. Risk Factors).

**Evolving regulation.** Adobe notes that jurisdictions worldwide are passing AI-specific regulations. It says the U.S. AI regulatory framework is still in development, with federal executive orders and state-level legislation. It also says obligations under the EU AI Act have taken effect and will be phased in through 2030, and that some Adobe operations are subject to it (Adobe, 2025, Item 1A. Risk Factors). Adobe warns that non-compliant companies may face administrative fines, and that it may need to change its business practices, contracts, and services (Adobe, 2025, Item 1A. Risk Factors). It also says regulation could:
- create inconsistencies across jurisdictions;
- raise compliance, governance, and R&D costs;
- increase exposure to investigations, proceedings, and claims;
- increase liability for customers' or users' AI use that is beyond Adobe's control (Adobe, 2025, Item 1A. Risk Factors).

Adobe states that it cannot guarantee future AI rules won't adversely affect it or conflict with its approach. Possible effects include costly changes to its AI offerings, delayed or halted development, changes to monetization or indemnity protections, regulatory action, competitive harm, and legal liability (Adobe, 2025, Item 1A. Risk Factors).

**Third-party AI models and intellectual property.** As Adobe offers more third-party AI models, it faces risks from how those models were developed and deployed. This includes cases where a third party may lack a proper license or consent for its training data. Adobe says this could lead to scrutiny and legal liability, including intellectual property infringement claims, which could cause reputational harm, loss of customers, and adverse effects on its business and financial results (Adobe, 2025, Item 1A. Risk Factors).

**Competition regulation.** Adobe says new competition regulations on AI development and deployment could impose new requirements on its markets, affecting its business and financial results (Adobe, 2025, Item 1A. Risk Factors).

**Costs and access to resources.** Adobe says uncertainty around AI may require significant additional investment in models, proprietary datasets, responsible-use frameworks, and approaches to attribute or compensate content creators. It has experienced, and may again experience, challenges accessing AI models, datasets, or hardware. It says AI costs, including computing costs, could hurt its margins, and that it cannot assume customers and users will adopt its AI solutions (Adobe, 2025, Item 1A. Risk Factors).

Passages sent to Claude:
- Adobe | Item 1A. Risk Factors (score 26.25)
- Adobe | Item 1A. Risk Factors (score 25.31)
- Adobe | Item 1A. Risk Factors (score 20.20)
- Adobe | Item 1. Business (score 18.18)
- Adobe | Item 1. Business (score 16.16)

You: What about Tesla?

Claude: Tesla's excerpts describe its AI focus and some related risks, but they don't include a dedicated AI risk section like the one I summarized for Adobe.

**Business focus on AI.** Tesla says it is "focused on bringing artificial intelligence ('AI') into the real world," through products such as FSD (Supervised) and Robotaxi, and through AI robots (including Optimus). It says its vehicles and energy systems "increasingly deliver AI-related and enhanced software and services" (Tesla, 2025, Item 1. Business; Tesla, 2025, Item 7. Management's Discussion).

**Development and ramp risk.** In Item 1A, Tesla says there is "no guarantee" it will successfully develop, timely introduce, or scale new products, services, and features, or that consumers will widely adopt them. It has experienced launch and production ramp delays before and may again. It also says its "future business depends on development of our driver assistance systems and autonomous driving solutions," including Cybercab, its purpose-built Robotaxi product (Tesla, 2025, Item 1A. Risk Factors).

**Trade and fiscal policy.** Item 7 says rapidly evolving trade and fiscal policy creates uncertainty in the automotive and energy markets. That uncertainty poses risks to the global supply chain and cost structure, which could have a "meaningfully adverse impact" on demand and profitability. Tesla says the current tariff regime will affect its energy generation and storage business more than its automotive business (Tesla, 2025, Item 7. Management's Discussion).

**Infrastructure investment.** Item 1 says Tesla is investing in compute infrastructure to train its neural networks, including expanding the Cortex training cluster at Gigafactory Texas, building Cortex 2, and a new collaboration with Samsung to manufacture advanced AI semiconductors in the U.S. (Tesla, 2025, Item 1. Business).

**Robotaxi.** Item 7 says Tesla launched its Robotaxi service in June 2025 and is working to expand it as a "service-driven business model" (Tesla, 2025, Item 7. Management's Discussion).

These excerpts don't include Tesla's full risk factor disclosures, so I can't say whether it discusses regulation, liability, intellectual property, or other AI-specific risks the way Adobe's excerpts do.

Passages sent to Claude:
- Tesla | Item 1. Business (score 8.08)
- Tesla | Item 1A. Risk Factors (score 6.46)
- Tesla | Item 1. Business (score 6.06)
- Tesla | Item 7. Management's Discussion (score 5.12)
- Tesla | Item 7. Management's Discussion (score 5.12)

You: quit
Goodbye.
