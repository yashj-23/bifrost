import re,sys
src=open(sys.argv[1]).read()
ex=src.split("## Example answer")[1].split("```")[1]
messy="Sure! Here you go:\n```\n"+ex.replace("THOUGHT CUES:","**Thought cues**").replace("BEHAVIORS:","Behaviours:").replace("- ","• ",2)+"\n```\nHope it helps"
HEAD={"identity":"identity","area":"area","i am":"iam","thought cues":"cues","choices":"choices","behaviors":"behaviors","behaviours":"behaviors","old emotions to drop":"emotions"}
def parse(t):
    out={k:[] for k in set(HEAD.values())}; cur=None
    for raw in t.splitlines():
        line=raw.strip().replace("**","")
        if not line or line.startswith("```"): continue
        m=re.match(r"^("+"|".join(sorted(HEAD,key=len,reverse=True))+r")\b\s*:?\s*(.*)$",line,re.I)
        key=m and m.group(1).lower()
        if m:
            cur=HEAD[key]
            if m.group(2): out[cur].append(m.group(2).strip())
            continue
        item=re.sub(r"^([-*•]|\d+\.)\s*","",line)
        if cur and item!=line: out[cur].append(item)
    return out
for name,t in [("clean",ex),("messy",messy)]:
    r=parse(t); print(name,{k:len(v) for k,v in sorted(r.items())}, "long:",[x for v in r.values() for x in v if len(x)>100])
