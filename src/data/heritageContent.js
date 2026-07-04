import porcelainVase from '../assets/images/porcelain-vase.png'
import porcelainBackdrop from '../assets/images/recognition-porcelain-bg.png'
import maskArtwork from '../assets/images/home-hero-mask.png'
import tieDyeArtwork from '../assets/images/tie-dye-demo.png'

export const heritageImages = {
  porcelainVase,
  porcelainBackdrop,
  maskArtwork,
  tieDyeArtwork,
}

export function resolveHeritageImage(key) {
  return heritageImages[key] || porcelainVase
}

export const galleryWorks = [
  { id: 301, title: '青花缠枝莲纹梅瓶', author: '墨染青花', category: 'porcelain', tag: '瓷器', likes: 326, imageKey: 'porcelainVase', position: '50% 46%', layout: 'tall', path: '瓷器 › 青花瓷 › 缠枝莲纹 › 清代', description: '器形端庄，缠枝莲纹层次舒展，呈现清代景德镇青花装饰的典型特征。' },
  { id: 302, title: '苏绣《玉堂富贵》局部', author: '绣时光', category: 'embroidery', tag: '刺绣', likes: 278, imageKey: 'tieDyeArtwork', position: '34% 55%', layout: 'tall', tone: 'warm', path: '刺绣 › 苏绣 › 花鸟纹 › 清代', description: '以细密针法表现花鸟层次，色彩雅致，寓意富贵吉祥。' },
  { id: 303, title: '京剧脸谱 · 关羽', author: '颜如戏', category: 'mask', tag: '脸谱', likes: 412, imageKey: 'maskArtwork', position: '24% 50%', layout: 'tall', path: '脸谱 › 整脸 › 红色 › 关羽', description: '红色整脸象征忠勇正直，是关羽舞台形象最具辨识度的视觉符号。' },
  { id: 304, title: '青花缠枝牡丹纹碗', author: '瓷语者', category: 'porcelain', tag: '瓷器', likes: 189, imageKey: 'porcelainBackdrop', position: '91% 38%', path: '瓷器 › 青花瓷 › 牡丹纹 › 明代', description: '碗身以缠枝牡丹为主题，纹样饱满，青花发色沉静。' },
  { id: 305, title: '粤绣 · 百鸟朝凤（局部）', author: '南粤绣娘', category: 'embroidery', tag: '刺绣', likes: 156, imageKey: 'tieDyeArtwork', position: '73% 42%', tone: 'warm', path: '刺绣 › 粤绣 › 百鸟朝凤 › 清代', description: '构图繁而有序，以多样针法塑造羽毛和花枝的质感。' },
  { id: 306, title: '京剧脸谱 · 张飞', author: '戏里乾坤', category: 'mask', tag: '脸谱', likes: 204, imageKey: 'maskArtwork', position: '17% 49%', path: '脸谱 › 蝴蝶脸 › 黑色 › 张飞', description: '黑色为主的脸谱突出张飞豪爽、勇猛而直率的人物性格。' },
  { id: 307, title: '青花荷塘清趣图盘', author: '景德镇记忆', category: 'porcelain', tag: '瓷器', likes: 167, imageKey: 'porcelainVase', position: '50% 82%', tone: 'soft', path: '瓷器 › 青花瓷 › 荷塘纹 › 清代', description: '盘心绘荷塘小景，留白疏朗，富有文人画意趣。' },
  { id: 308, title: '苏绣 · 云鹤延年', author: '绣艺江南', category: 'embroidery', tag: '刺绣', likes: 231, imageKey: 'tieDyeArtwork', position: '84% 65%', tone: 'deep', path: '刺绣 › 苏绣 › 云鹤纹 › 清代', description: '祥云与仙鹤组合表达延年益寿的吉祥寓意。' },
  { id: 309, title: '京剧脸谱 · 曹操', author: '戏韵人生', category: 'mask', tag: '脸谱', likes: 184, imageKey: 'maskArtwork', position: '34% 50%', tone: 'deep', path: '脸谱 › 白脸 › 曹操', description: '白色主调表现人物多疑、机敏的舞台性格。' },
]

export const knowledgeCards = {
  porcelain: [
    { id: 'porcelain-blue-white', type: 'knowledge', title: '青花瓷的钴料与发色', tag: '知识卡片', icon: '♙', summary: '青花以含钴矿物为呈色剂，在釉下绘制并经高温一次烧成。' },
    { id: 'lotus-scroll', type: 'knowledge', title: '缠枝莲纹的构成规律', tag: '知识卡片', icon: '✣', summary: '枝蔓连续回旋、花叶相间，形成绵延不断的节奏与吉祥寓意。' },
  ],
  embroidery: [
    { id: 'embroidery-stitches', type: 'knowledge', title: '传统刺绣的针法系统', tag: '知识卡片', icon: '✥', summary: '平针、套针、施针等针法共同塑造轮廓、色阶与肌理。' },
    { id: 'bird-flower', type: 'knowledge', title: '花鸟题材的吉祥寓意', tag: '知识卡片', icon: '❀', summary: '花与鸟通过谐音、品格和季节组合传达祝福。' },
  ],
  mask: [
    { id: 'opera-colors', type: 'knowledge', title: '京剧脸谱的色彩谱系', tag: '知识卡片', icon: '◉', summary: '红忠、黑直、白奸等色彩程式帮助观众快速理解人物性格。' },
    { id: 'mask-patterns', type: 'knowledge', title: '脸谱谱式与人物塑造', tag: '知识卡片', icon: '◇', summary: '整脸、三块瓦脸、十字门脸等谱式共同构成角色视觉语法。' },
  ],
}

export const knowledgeGraphs = {
  porcelain: { id: 'graph-porcelain', type: 'graph', title: '青花瓷知识关系图谱', tag: '知识图谱', icon: '⌘', summary: '连接器型、钴料、纹样、窑口与年代。', nodes: ['青花瓷', '景德镇', '缠枝莲', '梅瓶', '清代'] },
  embroidery: { id: 'graph-embroidery', type: 'graph', title: '传统刺绣知识关系图谱', tag: '知识图谱', icon: '⌘', summary: '连接绣种、针法、纹样、地域与寓意。', nodes: ['传统刺绣', '苏绣', '套针', '花鸟纹', '江南'] },
  mask: { id: 'graph-mask', type: 'graph', title: '京剧脸谱知识关系图谱', tag: '知识图谱', icon: '⌘', summary: '连接谱式、色彩、人物、行当与性格象征。', nodes: ['京剧脸谱', '红色', '整脸', '关羽', '忠勇'] },
}

export function getRecognitionResult(category = 'porcelain') {
  const type = ['porcelain', 'embroidery', 'mask'].includes(category) ? category : 'porcelain'
  const work = galleryWorks.find((item) => item.category === type)
  return {
    id: `recognition-${type}`,
    category: type,
    imageKey: work.imageKey,
    position: work.position,
    title: work.title,
    tag: work.tag,
    path: work.path,
    confidence: type === 'mask' ? 91 : type === 'embroidery' ? 82 : 86,
    summary: work.description,
    cards: knowledgeCards[type],
    graph: knowledgeGraphs[type],
  }
}
