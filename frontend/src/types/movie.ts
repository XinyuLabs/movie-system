/** 电影信息（对应后端 MovieDTO） */
export interface Movie {
  id: number
  title: string
  year: string
  directors: string
  actors: string
  genres: string
  region: string
  language: string
  releaseDate: string
  runtime: string
  aka: string
  rating: number
  votes: number
  summary: string
  posterUrl: string
  status: string
}
