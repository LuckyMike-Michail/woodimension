/** Platform-neutral contracts shared by the future Android/Web/Management API. */
export interface ProductRecord { id: string; name: string; description: string; materials: string[]; dimensions?: string; price?: string; availability?: string }
export interface ProductDesignRecord { id: string; reference: string; productId: string; material: string; customisation: Record<string, string>; previewUrl?: string; status: 'local' | 'exported' | 'submitted' | 'confirmed' }
export interface ManufacturingRequestRecord { id: string; designId: string; instructions?: string; status: 'draft' | 'submitted' | 'reviewing' | 'accepted' | 'declined' }
export interface OrderRecord { id: string; requestId: string; status: string; events: ProductionEventRecord[] }
export interface ProductionEventRecord { label: string; occurredAt?: string; notes?: string }
export interface ProductPassportRecord { code: string; productId: string; serial?: string; verified: boolean }
export interface AchievementRecord { id: string; title: string; unlockedAt?: string }
export interface CollectionRecord { productId: string; passportCode?: string; addedAt: string }
export interface CommunityPollRecord { id: string; question: string; options: string[]; closesAt?: string }

export interface WoodimensionApiClient {
  getProducts(): Promise<ProductRecord[]>;
  submitManufacturingRequest(request: ManufacturingRequestRecord): Promise<ManufacturingRequestRecord>;
  verifyPassport(code: string): Promise<ProductPassportRecord>;
}
