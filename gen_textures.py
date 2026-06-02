import struct,zlib,math,os
BASE=os.path.join(os.path.dirname(os.path.abspath(__file__)),"src","main","resources","assets","desert_of_the_real","textures","block")
os.makedirs(BASE,exist_ok=True)
def crc32(d):
    c=0xFFFFFFFF
    for b in d:
        c^=b
        for _ in range(8): c=(0xEDB88320^(c>>1)) if c&1 else c>>1
    return c^0xFFFFFFFF
def chunk(t,d):
    b=t+d; return struct.pack(">I",len(d))+b+struct.pack(">I",crc32(b))
def write_png(name,grid):
    raw=b""
    for row in grid:
        raw+=b"\x00"
        for r,g,b,a in row: raw+=bytes([r,g,b,a])
    comp=zlib.compress(raw,9)
    ihdr=chunk(b"IHDR",struct.pack(">IIBBBBB",16,16,8,6,0,0,0))
    with open(os.path.join(BASE,name+".png"),"wb") as f:
        f.write(b"\x89PNG\r\n\x1a\n"+ihdr+chunk(b"IDAT",comp)+chunk(b"IEND",b""))
    print(f"  {name}.png")
def p(r,g,b,a=255): return (r,g,b,a)
def G(fill): return [[fill]*16 for _ in range(16)]
def cl(v): return max(0,min(255,v))
def add(c,d): return tuple(cl(v+d) for v in c[:3])+(c[3],)
def blend(a,b,t): return tuple(cl(int(a[i]*(1-t)+b[i]*t)) for i in range(3))+(255,)
def nh(x,y,s=1):
    v=((x*73+y*19+s*37)^(x*31+y*71+s*11))
    return ((v*6364136223846793005+1442695040888963407)>>16 & 0xFFFF)/65535.0

def ruined_metal():
    g=G(p(0,0,0))
    STEEL=(28,26,25); DARK=(18,16,15); RUST_D=(72,28,8); RUST_M=(110,44,12); RUST_L=(140,62,18); WELD=(38,35,32)
    for y in range(16):
        for x in range(16):
            n=nh(x,y,1)*0.6+nh(x>>1,y>>1,2)*0.4
            base=blend(STEEL,DARK,n*0.5)
            rp=nh(x,y,3); ef=(abs(x-7.5)/7.5)**2*(abs(y-7.5)/7.5)**2; rp=rp*0.3+ef*0.7
            if rp>0.72: base=blend(RUST_M,RUST_L,nh(x,y,4))
            elif rp>0.58: base=blend(RUST_D,RUST_M,nh(x,y,5))
            g[y][x]=base+(255,)
    for sy in (4,11):
        for x in range(16): g[sy][x]=blend(g[sy][x][:3],WELD,0.6)+(255,)
    for sx in (2,9,14):
        ln=3+int(nh(sx,0,6)*8); sy0=int(nh(sx,1,7)*8)
        for sy in range(sy0,min(sy0+ln,16)):
            if nh(sx,sy,8)>0.3: g[sy][sx]=add(g[sy][sx],-20)
    write_png("ruined_metal_block",g)

def ruined_concrete():
    g=G(p(0,0,0))
    CL=(92,90,86); CM=(72,70,67); CD=(52,50,48); AGG=(108,102,96); CRK=(30,28,26); STN=(58,55,50)
    for y in range(16):
        for x in range(16):
            n=nh(x,y,1)*0.5+nh(x>>1,y>>1,2)*0.3+nh(x>>2,y>>2,3)*0.2
            base=blend(CM,CL,n)
            if nh(x,y,4)>0.75: base=blend(base[:3],STN,nh(x,y,5)*0.6)
            if nh(x,y,6)>0.82: base=blend(base[:3],AGG,0.7)
            g[y][x]=base+(255,)
    for x0,y0,x1,y1 in [(1,1,8,12),(6,0,10,16),(14,3,9,15),(3,9,13,13)]:
        steps=max(abs(x1-x0),abs(y1-y0))
        for s in range(steps+1):
            cx=x0+(x1-x0)*s//steps; cy2=y0+(y1-y0)*s//steps
            if 0<=cx<16 and 0<=cy2<16:
                g[cy2][cx]=CRK+(255,)
                if cx+1<16: g[cy2][cx+1]=add(g[cy2][cx+1],-15)
                if cy2+1<16: g[cy2+1][cx]=add(g[cy2+1][cx],-10)
    for jy in (5,10):
        for x in range(16): g[jy][x]=add(g[jy][x],-18)
    write_png("ruined_concrete_block",g)

def ash_block():
    g=G(p(0,0,0))
    for y in range(16):
        for x in range(16):
            layer=math.sin(y*1.2)*3
            n=nh(x,y,1)*8+nh(x*2,y*2,2)*4+nh(x*4,y*4,3)*2+layer
            v=cl(int(53+n-7)); warm=0 if y>8 else int((8-y)*0.3)
            g[y][x]=p(cl(v+warm),cl(v),cl(v-warm//2))
    for _ in range(6):
        px,py=int(nh(_,0,5)*16),int(nh(_,1,6)*16)
        g[py%16][px%16]=add(g[py%16][px%16],22)
    write_png("ash_block",g)

def scorched_earth():
    g=G(p(0,0,0))
    CHAR=(12,8,5); BROWN=(38,22,12); CRK=(6,4,3); EMB=(55,20,5)
    for y in range(16):
        for x in range(16):
            n=nh(x,y,1)*0.5+nh(x>>1,y>>1,2)*0.3+nh(x>>2,y>>2,3)*0.2
            g[y][x]=blend(CHAR,BROWN,n*0.6)+(255,)
    for x0,y0,x1,y1 in [(0,2,16,6),(0,12,16,9),(3,0,7,16),(11,0,9,16)]:
        steps=max(abs(x1-x0),abs(y1-y0))
        if steps==0: continue
        for s in range(steps+1):
            cx=(x0+(x1-x0)*s//steps)%16; cy=(y0+(y1-y0)*s//steps)%16
            g[cy][cx]=blend(CRK,EMB,0.25) if nh(cx,cy,4)>0.6 else CRK+(255,)
            for ddx,ddy in [(1,0),(-1,0),(0,1),(0,-1)]:
                g[(cy+ddy)%16][(cx+ddx)%16]=add(g[(cy+ddy)%16][(cx+ddx)%16],-8)
    write_png("scorched_earth_block",g)

def machine_cable_side():
    g=G(p(0,0,0))
    HOU=(18,16,18); HOU2=(28,26,28); RIV=(45,42,45)
    CO=(55,5,3); CM=(100,12,5); CI=(160,22,8)
    for y in range(16):
        for x in range(16):
            n=nh(x,y,1)*0.6+nh(x>>1,y>>1,2)*0.4
            g[y][x]=blend(HOU,HOU2,n)+(255,)
    for sx in (3,7,11):
        for y in range(16): g[y][sx]=add(g[y][sx],-12)
    for y in range(16):
        for x in range(16):
            dy=min(abs(y-7),abs(y-8))
            if dy==0: g[y][x]=CI+(255,)
            elif dy==1: g[y][x]=CM+(255,)
            elif dy==2: g[y][x]=CO+(255,)
            elif dy==3: g[y][x]=add(g[y][x],6)
    for ry,rx in [(1,1),(1,14),(14,1),(14,14),(7,0),(7,15),(0,7),(15,7)]:
        if 0<=ry<16 and 0<=rx<16: g[ry][rx]=RIV+(255,)
    for i in range(16): g[0][i]=add(g[0][i],-8); g[15][i]=add(g[15][i],-8)
    write_png("machine_cable_side",g)

def machine_cable_end():
    g=G(p(0,0,0))
    BG=(15,13,15); R1=(30,28,30); R2=(22,20,22); R3=(40,38,40)
    CO=(80,8,3); CM=(140,15,6); CI=(210,28,10)
    cx,cy=7.5,7.5
    for y in range(16):
        for x in range(16):
            dx=x-cx; dy2=y-cy; r=math.sqrt(dx*dx+dy2*dy2)
            if r<2.2: c=CI
            elif r<3.2: c=CM
            elif r<4.2: c=CO
            elif r<5.0: c=R3
            elif r<5.8: c=R2
            elif r<7.0: c=R1
            elif r<7.5: c=add(BG,4)
            else: c=BG
            n=int((nh(x,y,1)-0.5)*5)
            g[y][x]=tuple(cl(v+n) for v in c)+(255,)
    for i in range(16):
        g[7][i]=add(g[7][i],-5); g[8][i]=add(g[8][i],-5)
        g[i][7]=add(g[i][7],-5); g[i][8]=add(g[i][8],-5)
    write_png("machine_cable_end",g)

print("Generating V5 textures...")
ruined_metal(); ruined_concrete(); ash_block(); scorched_earth()
machine_cable_side(); machine_cable_end()
print("Done! 6 textures written to", BASE)
