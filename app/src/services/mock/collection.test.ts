import { beforeEach, describe, expect, it } from 'vitest'
import { mockCollection as service } from './collection'

const img = { image: new Blob(['a']), thumb: new Blob(['b'], { type: 'image/jpeg' }), width: 4, height: 3 }

describe('mockCollection', () => {
  beforeEach(() => localStorage.clear())

  async function setup() {
    const house = await service.createHouse({ title: ' 작품 ', memo: '' })
    const make = (name: string) => service.createCharacter({ houseId: house.id, name, memo: '', favorite: false })
    return { house, a: await make('가'), b: await make('나') }
  }

  it('사진을 넣으면 호감도와 순위가 오르고, 지워도 호감도는 남는다', async () => {
    const { a, b } = await setup()
    const photo = await service.addPhoto(b.id, img)
    expect((await service.listCharacters()).map((c) => [c.name, c.rank, c.affinity])).toEqual([
      ['나', 1, 1],
      ['가', 2, 0],
    ])
    await service.deletePhoto(b.id, photo.id)
    expect(await service.getCharacter(b.id)).toMatchObject({ affinity: 1, photoCount: 0 })
    expect((await service.getCharacter(a.id)).rank).toBe(2)
  })

  it('작품을 지우면 그 안의 친구와 사진도 지워진다', async () => {
    const { house, a } = await setup()
    await service.addPhoto(a.id, img)
    await service.deleteHouse(house.id)
    expect(await service.listCharacters()).toEqual([])
    expect(await service.recentPhotos()).toEqual([])
  })

  it('없는 것을 찾으면 한국어 오류', async () => {
    await expect(service.getHouse('x')).rejects.toThrow('작품을 찾을 수 없어요.')
  })
})
