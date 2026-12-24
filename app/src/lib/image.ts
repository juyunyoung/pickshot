/** 올릴 준비가 된 사진: 긴 변을 줄인 원본과 목록용 작은 사본 */
export interface PreparedImage {
  image: Blob
  thumb: Blob
  width: number
  height: number
}

const MAX_SIDE = 2048
const THUMB_SIDE = 480

/** 비율을 지키며 긴 변을 max 이하로 */
export function fitSize(width: number, height: number, max: number): { width: number; height: number } {
  const scale = Math.min(1, max / Math.max(width, height))
  return { width: Math.max(1, Math.round(width * scale)), height: Math.max(1, Math.round(height * scale)) }
}

/**
 * 사진을 기기에서 줄여 JPEG로 바꾼다. 투명 배경이 있을 수 있는 PNG는 PNG 그대로.
 * 다시 그리면서 촬영 위치 같은 숨은 정보(EXIF)도 빠진다.
 */
export async function prepareImage(file: File): Promise<PreparedImage> {
  const source = await decode(file)
  const type = file.type === 'image/png' ? 'image/png' : 'image/jpeg'
  const size = fitSize(source.naturalWidth, source.naturalHeight, MAX_SIDE)
  const image = await draw(source, size, type)
  const thumb = await draw(source, fitSize(size.width, size.height, THUMB_SIDE), type)
  return { image, thumb, ...size }
}

async function decode(file: File): Promise<HTMLImageElement> {
  const url = URL.createObjectURL(file)
  try {
    const img = new Image()
    img.src = url
    await img.decode()
    return img
  } catch {
    throw new Error('이 사진은 열 수 없어요. JPG나 PNG 사진으로 골라 주세요.')
  } finally {
    URL.revokeObjectURL(url)
  }
}

function draw(img: HTMLImageElement, size: { width: number; height: number }, type: string): Promise<Blob> {
  const canvas = document.createElement('canvas')
  canvas.width = size.width
  canvas.height = size.height
  const ctx = canvas.getContext('2d')
  if (!ctx) throw new Error('사진을 준비하지 못했어요. 다시 시도해 주세요.')
  if (type === 'image/jpeg') {
    // JPEG는 투명을 담지 못해 검게 나온다
    ctx.fillStyle = '#fff'
    ctx.fillRect(0, 0, size.width, size.height)
  }
  ctx.drawImage(img, 0, 0, size.width, size.height)
  return new Promise((resolve, reject) =>
    canvas.toBlob(
      (b) => (b ? resolve(b) : reject(new Error('사진을 준비하지 못했어요. 다시 시도해 주세요.'))),
      type,
      0.88,
    ),
  )
}
