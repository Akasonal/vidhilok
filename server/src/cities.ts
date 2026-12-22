/**
 * Cities Vidhilok serves (PRD: all of Bihar + Delhi NCR), plus "other" for people elsewhere.
 * Bihar is listed by its 38 districts (district HQ town in brackets where the names differ).
 * Maithili uses the Hindi (Devanagari) spelling of place names.
 */
export type CityTier = 'delhi_ncr' | 'patna' | 'bihar_other' | 'other';
export type City = { id: string; group: 'bihar' | 'delhi_ncr' | 'other'; tier: CityTier; name: { en: string; hi: string } };

const bihar = (id: string, en: string, hi: string): City => ({
  id,
  group: 'bihar',
  tier: id === 'patna' ? 'patna' : 'bihar_other',
  name: { en, hi },
});
const ncr = (id: string, en: string, hi: string): City => ({ id, group: 'delhi_ncr', tier: 'delhi_ncr', name: { en, hi } });

export const CITIES: City[] = [
  bihar('patna', 'Patna', 'पटना'),
  bihar('darbhanga', 'Darbhanga', 'दरभंगा'),
  bihar('madhubani', 'Madhubani', 'मधुबनी'),
  bihar('muzaffarpur', 'Muzaffarpur', 'मुज़फ़्फ़रपुर'),
  bihar('sitamarhi', 'Sitamarhi', 'सीतामढ़ी'),
  bihar('samastipur', 'Samastipur', 'समस्तीपुर'),
  bihar('begusarai', 'Begusarai', 'बेगूसराय'),
  bihar('saharsa', 'Saharsa', 'सहरसा'),
  bihar('supaul', 'Supaul', 'सुपौल'),
  bihar('madhepura', 'Madhepura', 'मधेपुरा'),
  bihar('purnia', 'Purnia', 'पूर्णिया'),
  bihar('katihar', 'Katihar', 'कटिहार'),
  bihar('araria', 'Araria', 'अररिया'),
  bihar('kishanganj', 'Kishanganj', 'किशनगंज'),
  bihar('sheohar', 'Sheohar', 'शिवहर'),
  bihar('vaishali', 'Vaishali (Hajipur)', 'वैशाली (हाजीपुर)'),
  bihar('khagaria', 'Khagaria', 'खगड़िया'),
  bihar('bhagalpur', 'Bhagalpur', 'भागलपुर'),
  bihar('munger', 'Munger', 'मुंगेर'),
  bihar('lakhisarai', 'Lakhisarai', 'लखीसराय'),
  bihar('sheikhpura', 'Sheikhpura', 'शेखपुरा'),
  bihar('jamui', 'Jamui', 'जमुई'),
  bihar('banka', 'Banka', 'बाँका'),
  bihar('gaya', 'Gaya', 'गया'),
  bihar('nalanda', 'Nalanda (Bihar Sharif)', 'नालंदा (बिहार शरीफ़)'),
  bihar('nawada', 'Nawada', 'नवादा'),
  bihar('jehanabad', 'Jehanabad', 'जहानाबाद'),
  bihar('arwal', 'Arwal', 'अरवल'),
  bihar('aurangabad', 'Aurangabad', 'औरंगाबाद'),
  bihar('rohtas', 'Rohtas (Sasaram)', 'रोहतास (सासाराम)'),
  bihar('kaimur', 'Kaimur (Bhabua)', 'कैमूर (भभुआ)'),
  bihar('buxar', 'Buxar', 'बक्सर'),
  bihar('bhojpur', 'Bhojpur (Arrah)', 'भोजपुर (आरा)'),
  bihar('saran', 'Saran (Chhapra)', 'सारण (छपरा)'),
  bihar('siwan', 'Siwan', 'सीवान'),
  bihar('gopalganj', 'Gopalganj', 'गोपालगंज'),
  bihar('east_champaran', 'East Champaran (Motihari)', 'पूर्वी चंपारण (मोतिहारी)'),
  bihar('west_champaran', 'West Champaran (Bettiah)', 'पश्चिमी चंपारण (बेतिया)'),
  ncr('delhi', 'Delhi', 'दिल्ली'),
  ncr('noida', 'Noida', 'नोएडा'),
  ncr('greater_noida', 'Greater Noida', 'ग्रेटर नोएडा'),
  ncr('ghaziabad', 'Ghaziabad', 'गाज़ियाबाद'),
  ncr('gurugram', 'Gurugram', 'गुरुग्राम'),
  ncr('faridabad', 'Faridabad', 'फ़रीदाबाद'),
  { id: 'other', group: 'other', tier: 'other', name: { en: 'Other city', hi: 'अन्य शहर' } },
];

const BY_ID = new Map(CITIES.map((c) => [c.id, c]));
export const findCity = (id: unknown): City | undefined => (typeof id === 'string' ? BY_ID.get(id) : undefined);
