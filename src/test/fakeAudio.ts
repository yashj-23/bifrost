// A small fake AudioContext for tests: counts nodes and records param automation.

export interface FakeParam {
  value: number
  events: { name: string; args: number[] }[]
  setValueAtTime(v: number, t: number): FakeParam
  linearRampToValueAtTime(v: number, t: number): FakeParam
  exponentialRampToValueAtTime(v: number, t: number): FakeParam
  cancelScheduledValues(t: number): FakeParam
}

function param(value = 0): FakeParam {
  const p: FakeParam = {
    value,
    events: [],
    setValueAtTime(v, t) { p.events.push({ name: 'set', args: [v, t] }); return p },
    linearRampToValueAtTime(v, t) { p.events.push({ name: 'linear', args: [v, t] }); return p },
    exponentialRampToValueAtTime(v, t) { p.events.push({ name: 'exp', args: [v, t] }); return p },
    cancelScheduledValues(t) { p.events.push({ name: 'cancel', args: [t] }); return p },
  }
  return p
}

export interface FakeNode {
  kind: string
  connections: FakeNode[]
  connect(n: FakeNode): FakeNode
  [key: string]: unknown
}

function node(kind: string, extra: Record<string, unknown> = {}): FakeNode {
  const n: FakeNode = {
    kind,
    connections: [],
    connect(t) { n.connections.push(t); return t },
    ...extra,
  }
  return n
}

export interface FakeOscillator extends FakeNode {
  type: string
  frequency: FakeParam
  started: number[]
  stopped: number[]
}

export function createFakeAudio(state: 'running' | 'suspended' = 'running') {
  const oscillators: FakeOscillator[] = []
  const gains: (FakeNode & { gain: FakeParam })[] = []
  const counts = { createOscillator: 0, resume: 0 }
  const ctx = {
    state: state as string,
    currentTime: 0,
    destination: node('destination'),
    createDynamicsCompressor: () => node('compressor', { threshold: param(), ratio: param() }),
    createGain: () => {
      const g = node('gain', { gain: param(1) }) as FakeNode & { gain: FakeParam }
      gains.push(g)
      return g
    },
    createDelay: () => node('delay', { delayTime: param() }),
    createBiquadFilter: () => node('biquad', { type: 'lowpass', frequency: param(350) }),
    createOscillator: () => {
      counts.createOscillator++
      const started: number[] = []
      const stopped: number[] = []
      const o = node('osc', {
        type: 'sine',
        frequency: param(440),
        started,
        stopped,
        start: (t = 0) => { started.push(t) },
        stop: (t = 0) => { stopped.push(t) },
      }) as FakeOscillator
      oscillators.push(o)
      return o
    },
    resume: async () => { counts.resume++; ctx.state = 'running' },
  }
  return { ctx, oscillators, gains, counts, asContext: () => ctx as unknown as AudioContext }
}
