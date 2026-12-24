import { describe, expect, it } from 'vitest'
import { fitSize } from './image'

describe('fitSize', () => {
  it('긴 변을 한도에 맞추고 비율을 지킨다', () => {
    expect(fitSize(4000, 3000, 2048)).toEqual({ width: 2048, height: 1536 })
    expect(fitSize(1000, 4000, 480)).toEqual({ width: 120, height: 480 })
  })

  it('작은 사진은 키우지 않는다', () => {
    expect(fitSize(300, 200, 480)).toEqual({ width: 300, height: 200 })
  })

  it('아주 길쭉해도 0이 되지 않는다', () => {
    expect(fitSize(10000, 1, 480)).toEqual({ width: 480, height: 1 })
  })
})
