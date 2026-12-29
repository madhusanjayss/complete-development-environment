import asyncio, edge_tts
async def main():
    vs = await edge_tts.list_voices()
    males = [v for v in vs if v.get('Gender') == 'Male' and v.get('Locale','').startswith(('en-US','en-GB','en-CA','en-AU'))]
    print(f"Total verified Male English neural voices (edge-tts): {len(males)}")
    for v in males:
        vt = v.get('VoiceTag', {})
        print(f"{v['ShortName']} | Gender={v['Gender']} | Locale={v['Locale']} | Cat={vt.get('ContentCategories')} | Pers={vt.get('VoicePersonalities')}")
asyncio.run(main())
